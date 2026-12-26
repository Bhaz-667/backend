import 'dart:async';

import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:uuid/uuid.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/models/api_models.dart';
import '../../../../core/models/tracking_models.dart';
import '../../../../core/network/api_client.dart';
import '../../../../core/utils/formatters.dart';
import '../../../../core/widgets/app_card.dart';
import '../../../../core/widgets/detail_row.dart';
import '../../../../core/widgets/technical_error_text.dart';
import '../../../send_money/widgets/amount_input_field.dart';
import '../../../send_money/widgets/network_option_tile.dart';
import '../../../send_money/widgets/recipient_phone_field.dart';

class MobileMoneyToCryptoScreen extends StatefulWidget {
  const MobileMoneyToCryptoScreen({super.key});

  @override
  State<MobileMoneyToCryptoScreen> createState() =>
      _MobileMoneyToCryptoScreenState();
}

class _MobileMoneyToCryptoScreenState
    extends State<MobileMoneyToCryptoScreen> {
  static const Duration _quoteDebounceDuration = Duration(milliseconds: 600);

  final ApiClient _api = ApiClient();
  final TextEditingController _amountController = TextEditingController();
  final TextEditingController _phoneController = TextEditingController();
  final TextEditingController _addressController = TextEditingController();

  int _amount = 0;
  String _phone = '';
  String _address = '';

  List<CryptoNetworkDto> _networks = const [];
  bool _loadingNetworks = false;
  ApiException? _networksError;
  CryptoNetworkDto? _selectedNetwork;

  MobileMoneyToCryptoQuoteDto? _quote;
  bool _loadingQuote = false;
  ApiException? _quoteError;
  Timer? _quoteDebounce;
  String? _quoteSignature;

  bool _initiating = false;
  ApiException? _initiateError;
  String? _pendingIdempotencyKey;
  String? _pendingPayloadSignature;

  int get _minAmount => _selectedNetwork?.minAmountFcfa ?? 100;
  int get _maxAmount => _selectedNetwork?.maxAmountFcfa ?? 200000;
  bool get _isAmountValid => _amount >= _minAmount && _amount <= _maxAmount;
  String get _normalizedPhone => normalizePhoneE164(_phone);
  bool get _isPhoneValid => isValidE164Phone(_normalizedPhone);
  bool get _isAddressValid => _address.trim().isNotEmpty;

  String? get _currentQuoteSignature {
    final code = _selectedNetwork?.networkCode;
    if (code == null || !_isAmountValid) return null;
    return '$_amount|$code';
  }

  bool get _canInitiate =>
      _isAmountValid &&
      _selectedNetwork?.networkCode != null &&
      _isPhoneValid &&
      _isAddressValid &&
      _quote != null &&
      !_loadingQuote &&
      !_initiating;

  @override
  void initState() {
    super.initState();
    _loadNetworks();
  }

  @override
  void dispose() {
    _quoteDebounce?.cancel();
    _amountController.dispose();
    _phoneController.dispose();
    _addressController.dispose();
    _api.close();
    super.dispose();
  }

  Future<void> _loadNetworks() async {
    setState(() {
      _loadingNetworks = true;
      _networksError = null;
    });
    try {
      final result = await _api.getNetworks();
      if (!mounted) return;
      setState(() {
        _networks = result;
        _loadingNetworks = false;
        final currentCode = _selectedNetwork?.networkCode;
        if (currentCode != null) {
          final matching =
              _networks.where((n) => n.networkCode == currentCode);
          _selectedNetwork = matching.isEmpty ? null : matching.first;
        }
      });
    } on ApiException catch (e) {
      if (!mounted) return;
      setState(() {
        _networksError = e;
        _loadingNetworks = false;
      });
    }
  }

  void _onAmountChanged(int value) {
    setState(() => _amount = value);
    _scheduleQuote();
    setState(() {});
  }

  void _onPhoneChanged(String value) {
    setState(() {
      _phone = value;
      _initiateError = null;
    });
  }

  void _onAddressChanged(String value) {
    setState(() {
      _address = value;
      _initiateError = null;
    });
  }

  void _selectNetwork(CryptoNetworkDto network) {
    setState(() {
      _selectedNetwork = network;
      _initiateError = null;
    });
    _scheduleQuote();
    setState(() {});
  }

  void _scheduleQuote() {
    _quoteDebounce?.cancel();
    final signature = _currentQuoteSignature;
    if (signature == null) {
      _quote = null;
      _quoteSignature = null;
      _loadingQuote = false;
      _quoteError = null;
      return;
    }
    if (_quoteSignature != signature) {
      _quote = null;
    }
    _loadingQuote = true;
    _quoteError = null;
    _quoteDebounce = Timer(_quoteDebounceDuration, _fetchQuote);
  }

  void _retryQuote() {
    final signature = _currentQuoteSignature;
    if (signature == null) return;
    _quoteDebounce?.cancel();
    _fetchQuote();
  }

  Future<void> _fetchQuote() async {
    final code = _selectedNetwork?.networkCode;
    final amount = _amount;
    if (code == null || amount < _minAmount || amount > _maxAmount) return;
    final signature = '$amount|$code';

    if (mounted) {
      setState(() {
        _loadingQuote = true;
        _quoteError = null;
      });
    }

    try {
      final result = await _api.getMobileMoneyToCryptoQuote(
        amountFcfa: amount,
        cryptoNetworkCode: code,
      );
      if (!mounted || _currentQuoteSignature != signature) return;
      setState(() {
        _quote = result;
        _quoteSignature = signature;
        _loadingQuote = false;
      });
    } on ApiException catch (e) {
      if (!mounted || _currentQuoteSignature != signature) return;
      setState(() {
        _quote = null;
        _quoteSignature = null;
        _quoteError = e;
        _loadingQuote = false;
      });
    }
  }

  Future<void> _onInitiate() async {
    if (!_canInitiate) return;
    final network = _selectedNetwork!;
    final code = network.networkCode!;
    final phone = _normalizedPhone;
    final address = _address.trim();
    final payloadSignature = '$_amount|$code|$phone|$address';

    if (_pendingIdempotencyKey == null ||
        _pendingPayloadSignature != payloadSignature) {
      _pendingIdempotencyKey = const Uuid().v4();
      _pendingPayloadSignature = payloadSignature;
    }

    setState(() {
      _initiating = true;
      _initiateError = null;
    });

    try {
      final result = await _api.initiateMobileMoneyToCrypto(
        amountFcfa: _amount,
        cryptoNetworkCode: code,
        payerPhoneNumber: phone,
        receptionAddress: address,
        idempotencyKey: _pendingIdempotencyKey!,
      );
      if (!mounted) return;

      final reference = result.reference;
      if (reference == null || reference.isEmpty) {
        setState(() {
          _initiating = false;
          _initiateError = const ApiException(errorCode: 'INVALID_RESPONSE');
        });
        return;
      }

      _pendingIdempotencyKey = null;
      _pendingPayloadSignature = null;
      final snapshot = TrackingSnapshot.fromM2cInitiation(
        result,
        quote: _quote,
        phoneOverride: phone,
        networkDisplayName: network.displayName,
      );
      context.pushReplacement(
        '/track/${Uri.encodeComponent(reference)}?flow=m2c',
        extra: snapshot,
      );
    } on ApiException catch (e) {
      if (!mounted) return;
      setState(() {
        _initiating = false;
        _initiateError = e;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final locale = context.language.code;
    final normalizedPhonePreview = _normalizedPhone;

    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.background,
        surfaceTintColor: Colors.transparent,
        title: Text(
          s.t('m2c.title'),
          style: const TextStyle(
            color: AppColors.textPrimary,
            fontSize: 17,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 28),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                s.t('m2c.subtitle'),
                style: const TextStyle(
                  color: AppColors.textSecondary,
                  fontSize: 13,
                  height: 1.4,
                ),
              ),
              const SizedBox(height: 20),
              AmountInputField(
                controller: _amountController,
                onChanged: _onAmountChanged,
              ),
              const SizedBox(height: 20),
              RecipientPhoneField(
                controller: _phoneController,
                label: s.t('m2c.payerPhoneLabel'),
                helpText: s.t('m2c.payerPhoneHelp'),
                onChanged: _onPhoneChanged,
              ),
              if (normalizedPhonePreview.isNotEmpty &&
                  !_isPhoneValid) ...[
                const SizedBox(height: 4),
                Text(
                  s.t('send.invalidForm'),
                  style: const TextStyle(
                    color: Color(0xFFB45309),
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
              const SizedBox(height: 20),
              Text(
                s.t('track.network'),
                style: const TextStyle(
                  color: AppColors.textSecondary,
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: 8),
              _buildNetworks(s),
              const SizedBox(height: 20),
              Text(
                s.t('m2c.receptionAddressLabel'),
                style: const TextStyle(
                  color: AppColors.textSecondary,
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: 8),
              Container(
                decoration: BoxDecoration(
                  color: AppColors.surface,
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: AppColors.border),
                ),
                child: TextField(
                  controller: _addressController,
                  autocorrect: false,
                  enableSuggestions: false,
                  decoration: InputDecoration(
                    border: InputBorder.none,
                    isDense: true,
                    contentPadding: const EdgeInsets.symmetric(
                      horizontal: 14,
                      vertical: 14,
                    ),
                    hintText: s.t('m2c.receptionAddressHint'),
                  ),
                  onChanged: _onAddressChanged,
                ),
              ),
              const SizedBox(height: 8),
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Icon(
                    Icons.info_outline,
                    size: 14,
                    color: AppColors.textSecondary,
                  ),
                  const SizedBox(width: 6),
                  Expanded(
                    child: Text(
                      s.t('m2c.receptionAddressHelp'),
                      style: const TextStyle(
                        color: AppColors.textSecondary,
                        fontSize: 12,
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 20),
              AppCard(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      s.t('m2c.quoteTitle'),
                      style: const TextStyle(
                        color: AppColors.textPrimary,
                        fontSize: 14,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 8),
                    if (_loadingQuote)
                      Row(
                        children: [
                          const SizedBox(
                            width: 16,
                            height: 16,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          ),
                          const SizedBox(width: 10),
                          Text(
                            s.t('send.quoteLoading'),
                            style: const TextStyle(
                              color: AppColors.textSecondary,
                              fontSize: 13,
                            ),
                          ),
                        ],
                      )
                    else if (_quoteError != null)
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            _quoteError!.friendlyMessage(s),
                            style: const TextStyle(
                              color: Colors.red,
                              fontSize: 13,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                          TechnicalErrorText(
                            _quoteError!.technicalDiagnostic,
                          ),
                          const SizedBox(height: 6),
                          TextButton(
                            onPressed: _retryQuote,
                            child: Text(s.t('send.quoteRetry')),
                          ),
                        ],
                      )
                    else if (_quote != null)
                      Column(
                        children: [
                          DetailRow(
                            label: s.t('send.exchangeRateApplied'),
                            value: s.t('send.rateValue', {
                              'rate': formatRate(
                                _quote!.exchangeRateApplied,
                                locale: locale,
                              ),
                            }),
                          ),
                          DetailRow(
                            label: s.t('m2c.grossUsdt'),
                            value: formatUsdt(
                              _quote!.grossUsdt,
                              locale: locale,
                            ),
                          ),
                          DetailRow(
                            label: s.t('m2c.commissionUsdt'),
                            value: formatUsdt(
                              _quote!.commissionUsdt,
                              locale: locale,
                            ),
                          ),
                          DetailRow(
                            label: s.t('m2c.commissionFcfa'),
                            value: formatFcfa(
                              _quote!.commissionFcfa,
                              locale: locale,
                            ),
                          ),
                          DetailRow(
                            label: s.t('m2c.networkFeeUsdt'),
                            value: formatUsdt(
                              _quote!.networkFeeUsdt,
                              locale: locale,
                            ),
                          ),
                          const Divider(height: 14, color: AppColors.border),
                          DetailRow(
                            label: s.t('m2c.netUsdt'),
                            value: formatUsdt(
                              _quote!.netUsdt,
                              locale: locale,
                            ),
                            emphasize: true,
                          ),
                        ],
                      )
                    else
                      Text(
                        s.t('m2c.quoteHint'),
                        style: const TextStyle(
                          color: AppColors.textSecondary,
                          fontSize: 13,
                        ),
                      ),
                  ],
                ),
              ),
              if (_initiateError != null) ...[
                const SizedBox(height: 16),
                AppCard(
                  borderColor: Colors.red.shade200,
                  color: const Color(0xFFFFF5F5),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(
                        Icons.error_outline,
                        color: Colors.red,
                        size: 20,
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              _initiateError!.friendlyMessage(s),
                              style: const TextStyle(
                                color: Colors.red,
                                fontSize: 13,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                            TechnicalErrorText(
                              _initiateError!.technicalDiagnostic,
                            ),
                            const SizedBox(height: 4),
                            TextButton(
                              onPressed: _initiating ? null : _onInitiate,
                              style: TextButton.styleFrom(
                                padding:
                                    const EdgeInsets.symmetric(vertical: 4),
                                minimumSize: const Size(0, 32),
                                tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                              ),
                              child: Text(s.t('common.retry')),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ],
              const SizedBox(height: 20),
              SizedBox(
                width: double.infinity,
                height: 52,
                child: ElevatedButton(
                  onPressed: _canInitiate ? _onInitiate : null,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: AppColors.primary,
                    foregroundColor: Colors.white,
                    disabledBackgroundColor: AppColors.border,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(14),
                    ),
                  ),
                  child: Text(
                    _initiating
                        ? s.t('m2c.initiating')
                        : s.t('m2c.initiate'),
                    style: const TextStyle(
                      fontSize: 16,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ),
              ),
              if (!_canInitiate && !_initiating) ...[
                const SizedBox(height: 10),
                Text(
                  s.t('m2c.missingFields'),
                  style: const TextStyle(
                    color: AppColors.textSecondary,
                    fontSize: 12,
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildNetworks(AppStrings s) {
    if (_loadingNetworks && _networks.isEmpty) {
      return AppCard(
        child: Row(
          children: [
            const SizedBox(
              width: 18,
              height: 18,
              child: CircularProgressIndicator(strokeWidth: 2),
            ),
            const SizedBox(width: 12),
            Text(
              s.t('send.networkLoading'),
              style: const TextStyle(
                color: AppColors.textSecondary,
                fontSize: 13,
              ),
            ),
          ],
        ),
      );
    }
    if (_networksError != null && _networks.isEmpty) {
      return AppCard(
        borderColor: Colors.red.shade200,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              s.t('send.networkError'),
              style: const TextStyle(
                color: Colors.red,
                fontWeight: FontWeight.w700,
                fontSize: 13,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              _networksError!.friendlyMessage(s),
              style: const TextStyle(
                color: AppColors.textSecondary,
                fontSize: 12,
              ),
            ),
            TechnicalErrorText(
              _networksError!.technicalDiagnostic,
            ),
            const SizedBox(height: 8),
            TextButton(
              onPressed: _loadNetworks,
              child: Text(s.t('common.retry')),
            ),
          ],
        ),
      );
    }
    if (_networks.isEmpty) {
      return AppCard(
        child: Text(
          s.t('send.noNetworks'),
          style: const TextStyle(
            color: AppColors.textSecondary,
            fontSize: 13,
          ),
        ),
      );
    }
    return Column(
      children: [
        for (var i = 0; i < _networks.length; i++) ...[
          NetworkOptionTile(
            network: _networks[i],
            isSelected:
                _selectedNetwork?.networkCode == _networks[i].networkCode,
            onTap: () => _selectNetwork(_networks[i]),
          ),
          if (i != _networks.length - 1) const SizedBox(height: 12),
        ],
      ],
    );
  }
}
