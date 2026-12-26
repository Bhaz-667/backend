import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import '../localization/app_strings.dart';
import '../models/api_models.dart';
import '../models/tracking_models.dart';

class ApiException implements Exception {
  final int? statusCode;
  final String? errorCode;
  final String? serverMessage;
  final List<ApiFieldError> fieldErrors;
  final bool isNetworkError;
  final bool isTimeout;
  final String? request;
  final String? details;

  const ApiException({
    this.statusCode,
    this.errorCode,
    this.serverMessage,
    this.fieldErrors = const [],
    this.isNetworkError = false,
    this.isTimeout = false,
    this.request,
    this.details,
  });

  factory ApiException.network({String? request, String? details}) =>
      ApiException(
        isNetworkError: true,
        request: request,
        details: details,
      );

  factory ApiException.timeout({String? request}) => ApiException(
        isNetworkError: true,
        isTimeout: true,
        request: request,
      );

  /// Résumé technique concis : code HTTP / exception / méthode + URL.
  String get technicalDiagnostic {
    final parts = <String>[];
    if (statusCode != null) {
      parts.add(
        errorCode == null || errorCode!.trim().isEmpty
            ? 'HTTP $statusCode'
            : 'HTTP $statusCode ($errorCode)',
      );
    } else if (isTimeout) {
      parts.add('Timeout ${ApiClient._requestTimeout.inSeconds}s');
    } else if (isNetworkError) {
      parts.add('Exception réseau');
    } else if (errorCode != null && errorCode!.trim().isNotEmpty) {
      parts.add(errorCode!);
    }
    if (details != null && details!.trim().isNotEmpty) {
      parts.add(_shortText(details!));
    }
    if (request != null && request!.trim().isNotEmpty) {
      parts.add(request!.trim());
    }
    return parts.join(' • ');
  }

  String friendlyMessage(AppStrings s) {
    if (isTimeout) return s.t('error.timeout');
    if (isNetworkError) return s.t('error.network');
    if (errorCode == 'INVALID_RESPONSE') return s.t('error.invalidResponse');

    switch (statusCode) {
      case 400:
        switch (errorCode) {
          case 'INVALID_RECEPTION_ADDRESS':
            return s.t('error.invalidReceptionAddress');
          case 'UNSUPPORTED_PHONE_NUMBER':
            return s.t('error.unsupportedPhone');
          case 'TRANSACTION_AMOUNT_OUT_OF_RANGE':
          case 'VALIDATION_ERROR':
            return errorCode == 'VALIDATION_ERROR' && fieldErrors.isNotEmpty
                ? s.t('error.badRequest')
                : s.t('error.amountRange');
          case 'AMOUNT_TOO_LOW_FOR_NETWORK_FEE':
            return s.t('error.amountTooLow');
          default:
            return s.t('error.badRequest');
        }
      case 403:
        return errorCode == 'BLACKLISTED_ENTITY'
            ? s.t('error.blacklisted')
            : s.t('error.forbidden');
      case 404:
        return s.t('error.notFound');
      case 409:
        return s.t('error.idempotency');
      case 429:
        return s.t('error.rateLimit');
      case 500:
        return s.t('error.server');
      case 503:
        return s.t('error.unavailable');
      default:
        return s.t('error.unexpected');
    }
  }

  @override
  String toString() {
    return 'ApiException(status=$statusCode, code=$errorCode, '
        'network=$isNetworkError, message=$serverMessage)';
  }
}

class ApiClient {
  static const Duration _requestTimeout = Duration(seconds: 20);

  final http.Client _client;
  final String _baseUrl;

  ApiClient({http.Client? httpClient, String? baseUrl})
      : _client = httpClient ?? http.Client(),
        _baseUrl = baseUrl ?? AppConfig.normalizedBaseUrl;

  void close() {
    _client.close();
  }

  Map<String, String> _headers({Map<String, String>? extra}) {
    return {
      ...AppConfig.defaultHeaders,
      ...?extra,
    };
  }

  Future<dynamic> _request(
    String method,
    String path, {
    Map<String, String>? queryParameters,
    Object? body,
    Map<String, String>? headers,
  }) async {
    var uri = Uri.parse('$_baseUrl$path');
    if (queryParameters != null && queryParameters.isNotEmpty) {
      uri = uri.replace(queryParameters: queryParameters);
    }
    final requestLabel = '$method $uri';

    http.Response response;
    try {
      final future = switch (method) {
        'GET' => _client.get(uri, headers: _headers(extra: headers)),
        'POST' => _client.post(
            uri,
            headers: _headers(extra: headers),
            body: body == null ? null : jsonEncode(body),
          ),
        _ => throw UnsupportedError('Méthode HTTP non supportée : $method'),
      };
      response = await future.timeout(_requestTimeout);
    } on TimeoutException {
      throw ApiException.timeout(request: requestLabel);
    } on ApiException {
      rethrow;
    } catch (e) {
      throw ApiException.network(
        request: requestLabel,
        details: e.toString(),
      );
    }

    final dynamic decoded = _decodeBody(response);
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw _buildError(response.statusCode, decoded, request: requestLabel);
    }
    return decoded;
  }

  dynamic _decodeBody(http.Response response) {
    if (response.statusCode == 204) return null;
    if (response.bodyBytes.isEmpty) return null;
    try {
      final text = utf8.decode(response.bodyBytes);
      if (text.trim().isEmpty) return null;
      return jsonDecode(text);
    } on FormatException {
      return null;
    }
  }

  ApiException _buildError(
    int statusCode,
    dynamic decoded, {
    String? request,
  }) {
    if (decoded is Map) {
      final map = Map<String, dynamic>.from(decoded);
      final fieldErrors = <ApiFieldError>[];
      final rawFieldErrors = map['fieldErrors'];
      if (rawFieldErrors is List) {
        for (final item in rawFieldErrors) {
          if (item is Map) {
            fieldErrors.add(
              ApiFieldError.fromJson(Map<String, dynamic>.from(item)),
            );
          }
        }
      }
      return ApiException(
        statusCode: statusCode,
        errorCode: map['errorCode']?.toString(),
        serverMessage: map['message']?.toString(),
        fieldErrors: fieldErrors,
        request: request,
      );
    }
    return ApiException(statusCode: statusCode, request: request);
  }

  Map<String, dynamic> _asMap(dynamic value) {
    if (value is Map) return Map<String, dynamic>.from(value);
    throw const ApiException(errorCode: 'INVALID_RESPONSE');
  }

  Future<List<CryptoNetworkDto>> getNetworks() async {
    final data = await _request('GET', '/api/v1/networks');
    if (data is! List) {
      throw const ApiException(errorCode: 'INVALID_RESPONSE');
    }
    final networks = <CryptoNetworkDto>[];
    for (final item in data) {
      if (item is Map) {
        final dto = CryptoNetworkDto.fromJson(Map<String, dynamic>.from(item));
        if (dto.networkCode != null && dto.isActiveOrDefault) {
          networks.add(dto);
        }
      }
    }
    return networks;
  }

  Future<ExchangeRateDto> getExchangeRate({
    String base = 'USDT',
    String quote = 'XOF',
  }) async {
    final data = await _request(
      'GET',
      '/api/v1/exchange-rates/current',
      queryParameters: {'base': base, 'quote': quote},
    );
    return ExchangeRateDto.fromJson(_asMap(data));
  }

  Future<TransactionQuoteDto> getCryptoToMobileMoneyQuote({
    required int amountFcfa,
    required String cryptoNetworkCode,
  }) async {
    final data = await _request(
      'POST',
      '/api/v1/transactions/quote',
      body: {
        'amountFcfa': amountFcfa,
        'cryptoNetworkCode': cryptoNetworkCode,
      },
    );
    return TransactionQuoteDto.fromJson(_asMap(data));
  }

  Future<TransactionInitiationDto> initiateCryptoToMobileMoney({
    required int amountFcfa,
    required String cryptoNetworkCode,
    required String destinationPhoneNumber,
    required String idempotencyKey,
  }) async {
    final data = await _request(
      'POST',
      '/api/v1/transactions',
      headers: {'Idempotency-Key': idempotencyKey},
      body: {
        'amountFcfa': amountFcfa,
        'cryptoNetworkCode': cryptoNetworkCode,
        'destinationPhoneNumber': destinationPhoneNumber,
      },
    );
    return TransactionInitiationDto.fromJson(_asMap(data));
  }

  Future<TransactionStatusDto> getCryptoToMobileMoneyStatus(
    String reference,
  ) async {
    final data = await _request(
      'GET',
      '/api/v1/transactions/${Uri.encodeComponent(reference)}',
    );
    return TransactionStatusDto.fromJson(_asMap(data));
  }

  Future<MobileMoneyToCryptoQuoteDto> getMobileMoneyToCryptoQuote({
    required int amountFcfa,
    required String cryptoNetworkCode,
  }) async {
    final data = await _request(
      'POST',
      '/api/v1/transactions/mobile-money-to-crypto/quote',
      body: {
        'amountFcfa': amountFcfa,
        'cryptoNetworkCode': cryptoNetworkCode,
      },
    );
    return MobileMoneyToCryptoQuoteDto.fromJson(_asMap(data));
  }

  Future<MobileMoneyToCryptoInitiationDto> initiateMobileMoneyToCrypto({
    required int amountFcfa,
    required String cryptoNetworkCode,
    required String payerPhoneNumber,
    required String receptionAddress,
    required String idempotencyKey,
  }) async {
    final data = await _request(
      'POST',
      '/api/v1/transactions/mobile-money-to-crypto',
      headers: {'Idempotency-Key': idempotencyKey},
      body: {
        'amountFcfa': amountFcfa,
        'cryptoNetworkCode': cryptoNetworkCode,
        'payerPhoneNumber': payerPhoneNumber,
        'receptionAddress': receptionAddress,
      },
    );
    return MobileMoneyToCryptoInitiationDto.fromJson(_asMap(data));
  }

  Future<MobileMoneyToCryptoStatusDto> getMobileMoneyToCryptoStatus(
    String reference,
  ) async {
    final data = await _request(
      'GET',
      '/api/v1/transactions/mobile-money-to-crypto/'
      '${Uri.encodeComponent(reference)}',
    );
    return MobileMoneyToCryptoStatusDto.fromJson(_asMap(data));
  }

  /// Recherche par référence : Flux 1 d'abord, puis Flux 2 uniquement si 404.
  Future<TrackingSnapshot> locateTransaction(String reference) async {
    try {
      final dto = await getCryptoToMobileMoneyStatus(reference);
      return TrackingSnapshot.fromC2mStatus(dto);
    } on ApiException catch (e) {
      if (e.statusCode != 404) rethrow;
    }
    final dto = await getMobileMoneyToCryptoStatus(reference);
    return TrackingSnapshot.fromM2cStatus(dto);
  }

  Future<TrackingSnapshot> fetchTrackingStatus(
    TrackingSnapshot previous,
  ) async {
    if (previous.isCryptoToMobileMoney) {
      final dto = await getCryptoToMobileMoneyStatus(previous.reference);
      return TrackingSnapshot.fromC2mStatus(dto, previous: previous);
    }
    final dto = await getMobileMoneyToCryptoStatus(previous.reference);
    return TrackingSnapshot.fromM2cStatus(dto, previous: previous);
  }

  Future<void> confirmMockPayout(String reference, bool success) async {
    await _request(
      'POST',
      '/api/v1/mock/mobile-money/payouts/'
      '${Uri.encodeComponent(reference)}/confirm',
      queryParameters: {'success': success.toString()},
    );
  }

  Future<void> confirmMockCollection(String reference, bool success) async {
    await _request(
      'POST',
      '/api/v1/mock/mobile-money/collections/'
      '${Uri.encodeComponent(reference)}/confirm',
      queryParameters: {'success': success.toString()},
    );
  }
}

String _shortText(String value, {int maxLength = 140}) {
  final singleLine = value.replaceAll(RegExp(r'\s+'), ' ').trim();
  if (singleLine.length <= maxLength) return singleLine;
  return '${singleLine.substring(0, maxLength - 1)}…';
}
