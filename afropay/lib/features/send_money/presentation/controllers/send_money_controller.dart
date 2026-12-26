import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:uuid/uuid.dart';

import '../../../../core/models/api_models.dart';
import '../../../../core/network/api_client.dart';
import '../../../../core/utils/formatters.dart';

/// Porte l'état du flux Crypto -> Mobile Money et les appels API associés.
class SendMoneyController extends ChangeNotifier {
  SendMoneyController({ApiClient? apiClient})
      : _api = apiClient ?? ApiClient();

  static const int _defaultMinAmount = 100;
  static const int _defaultMaxAmount = 200000;
  static const Duration quoteDebounceDuration = Duration(milliseconds: 600);

  final ApiClient _api;

  int amountFcfa = 0;
  String recipientPhoneInput = '';

  List<CryptoNetworkDto> networks = const [];
  bool loadingNetworks = false;
  ApiException? networksError;

  CryptoNetworkDto? selectedNetwork;

  double? exchangeRate;
  bool loadingRate = false;
  ApiException? rateError;

  TransactionQuoteDto? quote;
  bool loadingQuote = false;
  ApiException? quoteError;

  bool initiating = false;
  ApiException? initiateError;
  TransactionInitiationDto? initiated;

  Timer? _quoteDebounce;
  String? _quoteSignature;
  String? _pendingIdempotencyKey;
  String? _pendingPayloadSignature;
  bool _disposed = false;

  int get minAmount => selectedNetwork?.minAmountFcfa ?? _defaultMinAmount;
  int get maxAmount => selectedNetwork?.maxAmountFcfa ?? _defaultMaxAmount;
  bool get isAmountValid => amountFcfa >= minAmount && amountFcfa <= maxAmount;

  String get normalizedPhone => normalizePhoneE164(recipientPhoneInput);
  bool get isPhoneValid => isValidE164Phone(normalizedPhone);

  bool get canInitiate =>
      isAmountValid &&
      selectedNetwork?.networkCode != null &&
      isPhoneValid &&
      quote != null &&
      !loadingQuote &&
      !initiating;

  String? get _currentQuoteSignature {
    final code = selectedNetwork?.networkCode;
    if (code == null || !isAmountValid) return null;
    return '$amountFcfa|$code';
  }

  void _safeNotify() {
    if (!_disposed) notifyListeners();
  }

  Future<void> loadReferenceData() async {
    await Future.wait([loadNetworks(), loadRate()]);
  }

  Future<void> loadNetworks() async {
    loadingNetworks = true;
    networksError = null;
    _safeNotify();
    try {
      final result = await _api.getNetworks();
      networks = List.unmodifiable(result);
      final currentCode = selectedNetwork?.networkCode;
      if (currentCode != null) {
        final matching = networks.where((n) => n.networkCode == currentCode);
        selectedNetwork = matching.isEmpty ? null : matching.first;
      }
      loadingNetworks = false;
      _safeNotify();
    } on ApiException catch (e) {
      networksError = e;
      loadingNetworks = false;
      _safeNotify();
    }
  }

  Future<void> loadRate() async {
    loadingRate = true;
    rateError = null;
    _safeNotify();
    try {
      final result = await _api.getExchangeRate();
      exchangeRate = result.rate;
      loadingRate = false;
      _safeNotify();
    } on ApiException catch (e) {
      rateError = e;
      loadingRate = false;
      _safeNotify();
    }
  }

  Future<void> refreshRate() async {
    await loadRate();
    final signature = _currentQuoteSignature;
    if (signature == null) return;
    if (quote != null && _quoteSignature == signature) return;
    _quoteDebounce?.cancel();
    await _fetchQuote();
  }

  void setAmount(int value) {
    if (amountFcfa == value) return;
    amountFcfa = value;
    initiateError = null;
    _scheduleQuote();
    _safeNotify();
  }

  void setRecipientPhone(String value) {
    if (recipientPhoneInput == value) return;
    recipientPhoneInput = value;
    initiateError = null;
    _safeNotify();
  }

  void selectNetwork(CryptoNetworkDto network) {
    selectedNetwork = network;
    initiateError = null;
    _scheduleQuote();
    _safeNotify();
  }

  void _scheduleQuote() {
    _quoteDebounce?.cancel();
    final signature = _currentQuoteSignature;
    if (signature == null) {
      quote = null;
      _quoteSignature = null;
      loadingQuote = false;
      quoteError = null;
      return;
    }
    if (_quoteSignature != signature) {
      quote = null;
    }
    loadingQuote = true;
    quoteError = null;
    _quoteDebounce = Timer(quoteDebounceDuration, _fetchQuote);
  }

  void ensureQuote() {
    final signature = _currentQuoteSignature;
    if (signature == null) return;
    if (quote != null && _quoteSignature == signature) return;
    _quoteDebounce?.cancel();
    _fetchQuote();
  }

  void retryQuoteNow() {
    final signature = _currentQuoteSignature;
    if (signature == null) return;
    _quoteDebounce?.cancel();
    _fetchQuote();
  }

  Future<void> _fetchQuote() async {
    final network = selectedNetwork;
    final code = network?.networkCode;
    final amount = amountFcfa;
    if (code == null || amount < minAmount || amount > maxAmount) return;

    final signature = '$amount|$code';
    loadingQuote = true;
    quoteError = null;
    _safeNotify();

    try {
      final result = await _api.getCryptoToMobileMoneyQuote(
        amountFcfa: amount,
        cryptoNetworkCode: code,
      );
      if (_currentQuoteSignature != signature) return;
      quote = result;
      _quoteSignature = signature;
      loadingQuote = false;
      _safeNotify();
    } on ApiException catch (e) {
      if (_currentQuoteSignature != signature) return;
      quote = null;
      _quoteSignature = null;
      quoteError = e;
      loadingQuote = false;
      _safeNotify();
    }
  }

  Future<TransactionInitiationDto?> initiate() async {
    final code = selectedNetwork?.networkCode;
    final phone = normalizedPhone;
    if (code == null || !isAmountValid || !isPhoneValid) {
      initiateError = const ApiException(
        statusCode: 400,
        errorCode: 'VALIDATION_ERROR',
      );
      _safeNotify();
      return null;
    }

    final payloadSignature = '$amountFcfa|$code|$phone';
    if (_pendingIdempotencyKey == null ||
        _pendingPayloadSignature != payloadSignature) {
      _pendingIdempotencyKey = const Uuid().v4();
      _pendingPayloadSignature = payloadSignature;
    }

    initiating = true;
    initiateError = null;
    _safeNotify();

    try {
      final result = await _api.initiateCryptoToMobileMoney(
        amountFcfa: amountFcfa,
        cryptoNetworkCode: code,
        destinationPhoneNumber: phone,
        idempotencyKey: _pendingIdempotencyKey!,
      );
      initiated = result;
      _pendingIdempotencyKey = null;
      _pendingPayloadSignature = null;
      initiating = false;
      _safeNotify();
      return result;
    } on ApiException catch (e) {
      // La clé est conservée pour réessayer le même payload.
      initiateError = e;
      initiating = false;
      _safeNotify();
      return null;
    }
  }

  @override
  void dispose() {
    _disposed = true;
    _quoteDebounce?.cancel();
    _api.close();
    super.dispose();
  }
}
