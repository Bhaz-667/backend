import '../utils/formatters.dart';

/// DTOs tolérants : champs absents/nullables et BigDecimal parsé depuis un
/// nombre ou une chaîne de caractères.

class CryptoNetworkDto {
  final String? networkCode;
  final String? displayName;
  final double? estimatedNetworkFee;
  final int? minAmountFcfa;
  final int? maxAmountFcfa;
  final int? confirmationsRequired;
  final bool? isActive;

  const CryptoNetworkDto({
    this.networkCode,
    this.displayName,
    this.estimatedNetworkFee,
    this.minAmountFcfa,
    this.maxAmountFcfa,
    this.confirmationsRequired,
    this.isActive,
  });

  factory CryptoNetworkDto.fromJson(Map<String, dynamic> json) {
    return CryptoNetworkDto(
      networkCode: json['networkCode']?.toString(),
      displayName: json['displayName']?.toString(),
      estimatedNetworkFee: parseDecimal(json['estimatedNetworkFee']),
      minAmountFcfa: parseIntValue(json['minAmountFcfa']),
      maxAmountFcfa: parseIntValue(json['maxAmountFcfa']),
      confirmationsRequired: parseIntValue(json['confirmationsRequired']),
      isActive: parseBoolValue(json['isActive']),
    );
  }

  bool get isActiveOrDefault => isActive ?? true;

  String get label {
    final name = displayName;
    if (name != null && name.trim().isNotEmpty) return name;
    return networkCodeLabel(networkCode) ?? networkCode ?? '';
  }
}

class ExchangeRateDto {
  final String? baseCurrency;
  final String? quoteCurrency;
  final double? rate;
  final DateTime? effectiveFrom;

  const ExchangeRateDto({
    this.baseCurrency,
    this.quoteCurrency,
    this.rate,
    this.effectiveFrom,
  });

  factory ExchangeRateDto.fromJson(Map<String, dynamic> json) {
    return ExchangeRateDto(
      baseCurrency: json['baseCurrency']?.toString(),
      quoteCurrency: json['quoteCurrency']?.toString(),
      rate: parseDecimal(json['rate']),
      effectiveFrom: parseDateValue(json['effectiveFrom']),
    );
  }
}

class TransactionQuoteDto {
  final double? amountFcfa;
  final String? cryptoNetworkCode;
  final double? exchangeRateApplied;
  final double? amountUsdt;
  final double? estimatedNetworkFee;
  final double? commissionFcfa;
  final double? netPayoutFcfa;

  const TransactionQuoteDto({
    this.amountFcfa,
    this.cryptoNetworkCode,
    this.exchangeRateApplied,
    this.amountUsdt,
    this.estimatedNetworkFee,
    this.commissionFcfa,
    this.netPayoutFcfa,
  });

  factory TransactionQuoteDto.fromJson(Map<String, dynamic> json) {
    return TransactionQuoteDto(
      amountFcfa: parseDecimal(json['amountFcfa']),
      cryptoNetworkCode: json['cryptoNetworkCode']?.toString(),
      exchangeRateApplied: parseDecimal(json['exchangeRateApplied']),
      amountUsdt: parseDecimal(json['amountUsdt']),
      estimatedNetworkFee: parseDecimal(json['estimatedNetworkFee']),
      commissionFcfa: parseDecimal(json['commissionFcfa']),
      netPayoutFcfa: parseDecimal(json['netPayoutFcfa']),
    );
  }
}

class TransactionInitiationDto {
  final String? reference;
  final String? status;
  final double? amountFcfa;
  final double? amountUsdt;
  final double? exchangeRateApplied;
  final CryptoNetworkDto? cryptoNetwork;
  final String? depositAddress;
  final int? requiredConfirmations;
  final String? destinationPhoneNumber;
  final String? mobileMoneyOperator;
  final DateTime? expiresAt;
  final DateTime? createdAt;

  const TransactionInitiationDto({
    this.reference,
    this.status,
    this.amountFcfa,
    this.amountUsdt,
    this.exchangeRateApplied,
    this.cryptoNetwork,
    this.depositAddress,
    this.requiredConfirmations,
    this.destinationPhoneNumber,
    this.mobileMoneyOperator,
    this.expiresAt,
    this.createdAt,
  });

  factory TransactionInitiationDto.fromJson(Map<String, dynamic> json) {
    final networkJson = json['cryptoNetwork'];
    return TransactionInitiationDto(
      reference: json['reference']?.toString(),
      status: json['status']?.toString(),
      amountFcfa: parseDecimal(json['amountFcfa']),
      amountUsdt: parseDecimal(json['amountUsdt']),
      exchangeRateApplied: parseDecimal(json['exchangeRateApplied']),
      cryptoNetwork: networkJson is Map
          ? CryptoNetworkDto.fromJson(Map<String, dynamic>.from(networkJson))
          : null,
      depositAddress: json['depositAddress']?.toString(),
      requiredConfirmations: parseIntValue(json['requiredConfirmations']),
      destinationPhoneNumber: json['destinationPhoneNumber']?.toString(),
      mobileMoneyOperator: json['mobileMoneyOperator']?.toString(),
      expiresAt: parseDateValue(json['expiresAt']),
      createdAt: parseDateValue(json['createdAt']),
    );
  }
}

class TransactionStatusDto {
  final String? reference;
  final String? status;
  final double? amountFcfa;
  final double? amountUsdt;
  final String? depositAddress;
  final String? onChainTxHash;
  final int? currentConfirmations;
  final int? requiredConfirmations;
  final DateTime? expiresAt;
  final DateTime? completedAt;
  final String? failureReason;
  final DateTime? createdAt;

  const TransactionStatusDto({
    this.reference,
    this.status,
    this.amountFcfa,
    this.amountUsdt,
    this.depositAddress,
    this.onChainTxHash,
    this.currentConfirmations,
    this.requiredConfirmations,
    this.expiresAt,
    this.completedAt,
    this.failureReason,
    this.createdAt,
  });

  factory TransactionStatusDto.fromJson(Map<String, dynamic> json) {
    return TransactionStatusDto(
      reference: json['reference']?.toString(),
      status: json['status']?.toString(),
      amountFcfa: parseDecimal(json['amountFcfa']),
      amountUsdt: parseDecimal(json['amountUsdt']),
      depositAddress: json['depositAddress']?.toString(),
      onChainTxHash: json['onChainTxHash']?.toString(),
      currentConfirmations: parseIntValue(json['currentConfirmations']),
      requiredConfirmations: parseIntValue(json['requiredConfirmations']),
      expiresAt: parseDateValue(json['expiresAt']),
      completedAt: parseDateValue(json['completedAt']),
      failureReason: json['failureReason']?.toString(),
      createdAt: parseDateValue(json['createdAt']),
    );
  }
}

class MobileMoneyToCryptoQuoteDto {
  final double? amountFcfa;
  final String? cryptoNetworkCode;
  final double? exchangeRateApplied;
  final double? grossUsdt;
  final double? commissionUsdt;
  final double? commissionFcfa;
  final double? networkFeeUsdt;
  final double? netUsdt;

  const MobileMoneyToCryptoQuoteDto({
    this.amountFcfa,
    this.cryptoNetworkCode,
    this.exchangeRateApplied,
    this.grossUsdt,
    this.commissionUsdt,
    this.commissionFcfa,
    this.networkFeeUsdt,
    this.netUsdt,
  });

  factory MobileMoneyToCryptoQuoteDto.fromJson(Map<String, dynamic> json) {
    return MobileMoneyToCryptoQuoteDto(
      amountFcfa: parseDecimal(json['amountFcfa']),
      cryptoNetworkCode: json['cryptoNetworkCode']?.toString(),
      exchangeRateApplied: parseDecimal(json['exchangeRateApplied']),
      grossUsdt: parseDecimal(json['grossUsdt']),
      commissionUsdt: parseDecimal(json['commissionUsdt']),
      commissionFcfa: parseDecimal(json['commissionFcfa']),
      networkFeeUsdt: parseDecimal(json['networkFeeUsdt']),
      netUsdt: parseDecimal(json['netUsdt']),
    );
  }
}

class MobileMoneyToCryptoInitiationDto {
  final String? reference;
  final String? status;
  final double? amountFcfa;
  final String? cryptoNetworkCode;
  final double? exchangeRateApplied;
  final double? grossUsdt;
  final double? commissionUsdt;
  final double? networkFeeUsdt;
  final double? netUsdt;
  final String? receptionAddress;
  final String? payerOperator;
  final DateTime? expiresAt;
  final DateTime? createdAt;

  const MobileMoneyToCryptoInitiationDto({
    this.reference,
    this.status,
    this.amountFcfa,
    this.cryptoNetworkCode,
    this.exchangeRateApplied,
    this.grossUsdt,
    this.commissionUsdt,
    this.networkFeeUsdt,
    this.netUsdt,
    this.receptionAddress,
    this.payerOperator,
    this.expiresAt,
    this.createdAt,
  });

  factory MobileMoneyToCryptoInitiationDto.fromJson(Map<String, dynamic> json) {
    return MobileMoneyToCryptoInitiationDto(
      reference: json['reference']?.toString(),
      status: json['status']?.toString(),
      amountFcfa: parseDecimal(json['amountFcfa']),
      cryptoNetworkCode: json['cryptoNetworkCode']?.toString(),
      exchangeRateApplied: parseDecimal(json['exchangeRateApplied']),
      grossUsdt: parseDecimal(json['grossUsdt']),
      commissionUsdt: parseDecimal(json['commissionUsdt']),
      networkFeeUsdt: parseDecimal(json['networkFeeUsdt']),
      netUsdt: parseDecimal(json['netUsdt']),
      receptionAddress: json['receptionAddress']?.toString(),
      payerOperator: json['payerOperator']?.toString(),
      expiresAt: parseDateValue(json['expiresAt']),
      createdAt: parseDateValue(json['createdAt']),
    );
  }
}

class MobileMoneyToCryptoStatusDto {
  final String? reference;
  final String? status;
  final String? message;
  final double? amountFcfa;
  final String? cryptoNetworkCode;
  final double? netUsdt;
  final String? receptionAddress;
  final String? onChainTxHash;
  final String? explorerUrl;
  final DateTime? expiresAt;
  final DateTime? completedAt;
  final DateTime? createdAt;

  const MobileMoneyToCryptoStatusDto({
    this.reference,
    this.status,
    this.message,
    this.amountFcfa,
    this.cryptoNetworkCode,
    this.netUsdt,
    this.receptionAddress,
    this.onChainTxHash,
    this.explorerUrl,
    this.expiresAt,
    this.completedAt,
    this.createdAt,
  });

  factory MobileMoneyToCryptoStatusDto.fromJson(Map<String, dynamic> json) {
    return MobileMoneyToCryptoStatusDto(
      reference: json['reference']?.toString(),
      status: json['status']?.toString(),
      message: json['message']?.toString(),
      amountFcfa: parseDecimal(json['amountFcfa']),
      cryptoNetworkCode: json['cryptoNetworkCode']?.toString(),
      netUsdt: parseDecimal(json['netUsdt']),
      receptionAddress: json['receptionAddress']?.toString(),
      onChainTxHash: json['onChainTxHash']?.toString(),
      explorerUrl: json['explorerUrl']?.toString(),
      expiresAt: parseDateValue(json['expiresAt']),
      completedAt: parseDateValue(json['completedAt']),
      createdAt: parseDateValue(json['createdAt']),
    );
  }
}

class ApiFieldError {
  final String? field;
  final String? rejectedValue;
  final String? message;

  const ApiFieldError({this.field, this.rejectedValue, this.message});

  factory ApiFieldError.fromJson(Map<String, dynamic> json) {
    return ApiFieldError(
      field: json['field']?.toString(),
      rejectedValue: json['rejectedValue']?.toString(),
      message: json['message']?.toString(),
    );
  }
}

String? networkCodeLabel(String? code) {
  if (code == null || code.trim().isEmpty) return null;
  switch (code) {
    case 'USDT_TRC20':
      return 'USDT-TRC20';
    case 'USDT_BEP20':
      return 'USDT-BEP20';
    default:
      return code.replaceAll('_', '-');
  }
}
