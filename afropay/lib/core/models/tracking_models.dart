import 'api_models.dart';

enum TrackingFlow { cryptoToMobileMoney, mobileMoneyToCrypto }

/// Vue unifiée d'une transaction pour l'écran de suivi en direct (Flux 1 & 2).
class TrackingSnapshot {
  final String reference;
  final TrackingFlow flow;
  final String status;

  final double? amountFcfa;
  final double? amountUsdt;
  final double? exchangeRateApplied;

  // Flux 1 (Crypto -> Mobile Money)
  final double? estimatedNetworkFee;
  final double? commissionFcfa;
  final double? netPayoutFcfa;

  // Flux 2 (Mobile Money -> Crypto)
  final double? grossUsdt;
  final double? commissionUsdt;
  final double? networkFeeUsdt;
  final double? netUsdt;

  final String? networkCode;
  final String? networkDisplayName;
  final String? phoneNumber;
  final String? operatorName;

  final String? depositAddress;
  final String? receptionAddress;
  final int? requiredConfirmations;
  final int? currentConfirmations;

  final String? onChainTxHash;
  final String? explorerUrl;
  final String? failureReason;
  final String? message;

  final DateTime? expiresAt;
  final DateTime? completedAt;
  final DateTime? createdAt;

  const TrackingSnapshot({
    required this.reference,
    required this.flow,
    required this.status,
    this.amountFcfa,
    this.amountUsdt,
    this.exchangeRateApplied,
    this.estimatedNetworkFee,
    this.commissionFcfa,
    this.netPayoutFcfa,
    this.grossUsdt,
    this.commissionUsdt,
    this.networkFeeUsdt,
    this.netUsdt,
    this.networkCode,
    this.networkDisplayName,
    this.phoneNumber,
    this.operatorName,
    this.depositAddress,
    this.receptionAddress,
    this.requiredConfirmations,
    this.currentConfirmations,
    this.onChainTxHash,
    this.explorerUrl,
    this.failureReason,
    this.message,
    this.expiresAt,
    this.completedAt,
    this.createdAt,
  });

  bool get isCryptoToMobileMoney =>
      flow == TrackingFlow.cryptoToMobileMoney;

  bool get isTerminal => const {
        'COMPLETED',
        'REFUNDED',
        'FAILED',
        'EXPIRED',
        'CANCELLED',
      }.contains(status);

  String? get resolvedNetworkName =>
      networkDisplayName ?? networkCodeLabel(networkCode);

  factory TrackingSnapshot.fromC2mInitiation(
    TransactionInitiationDto dto, {
    TransactionQuoteDto? quote,
    String? phoneOverride,
    String? networkDisplayName,
  }) {
    return TrackingSnapshot(
      reference: dto.reference ?? '',
      flow: TrackingFlow.cryptoToMobileMoney,
      status: dto.status ?? 'PENDING',
      amountFcfa: dto.amountFcfa ?? quote?.amountFcfa,
      amountUsdt: dto.amountUsdt ?? quote?.amountUsdt,
      exchangeRateApplied:
          dto.exchangeRateApplied ?? quote?.exchangeRateApplied,
      estimatedNetworkFee:
          quote?.estimatedNetworkFee ?? dto.cryptoNetwork?.estimatedNetworkFee,
      commissionFcfa: quote?.commissionFcfa,
      netPayoutFcfa: quote?.netPayoutFcfa,
      networkCode: dto.cryptoNetwork?.networkCode,
      networkDisplayName:
          dto.cryptoNetwork?.displayName ?? networkDisplayName,
      phoneNumber: dto.destinationPhoneNumber ?? phoneOverride,
      operatorName: dto.mobileMoneyOperator,
      depositAddress: dto.depositAddress,
      requiredConfirmations: dto.requiredConfirmations,
      expiresAt: dto.expiresAt,
      createdAt: dto.createdAt,
    );
  }

  factory TrackingSnapshot.fromC2mStatus(
    TransactionStatusDto dto, {
    TrackingSnapshot? previous,
  }) {
    return TrackingSnapshot(
      reference: dto.reference ?? previous?.reference ?? '',
      flow: TrackingFlow.cryptoToMobileMoney,
      status: dto.status ?? previous?.status ?? 'PENDING',
      amountFcfa: dto.amountFcfa ?? previous?.amountFcfa,
      amountUsdt: dto.amountUsdt ?? previous?.amountUsdt,
      exchangeRateApplied: previous?.exchangeRateApplied,
      estimatedNetworkFee: previous?.estimatedNetworkFee,
      commissionFcfa: previous?.commissionFcfa,
      netPayoutFcfa: previous?.netPayoutFcfa,
      networkCode: previous?.networkCode,
      networkDisplayName: previous?.networkDisplayName,
      phoneNumber: previous?.phoneNumber,
      operatorName: previous?.operatorName,
      depositAddress: dto.depositAddress ?? previous?.depositAddress,
      requiredConfirmations:
          dto.requiredConfirmations ?? previous?.requiredConfirmations,
      currentConfirmations:
          dto.currentConfirmations ?? previous?.currentConfirmations,
      onChainTxHash: dto.onChainTxHash ?? previous?.onChainTxHash,
      failureReason: dto.failureReason ?? previous?.failureReason,
      expiresAt: dto.expiresAt ?? previous?.expiresAt,
      completedAt: dto.completedAt ?? previous?.completedAt,
      createdAt: dto.createdAt ?? previous?.createdAt,
    );
  }

  factory TrackingSnapshot.fromM2cInitiation(
    MobileMoneyToCryptoInitiationDto dto, {
    MobileMoneyToCryptoQuoteDto? quote,
    String? phoneOverride,
    String? networkDisplayName,
  }) {
    final gross = dto.grossUsdt ?? quote?.grossUsdt;
    return TrackingSnapshot(
      reference: dto.reference ?? '',
      flow: TrackingFlow.mobileMoneyToCrypto,
      status: dto.status ?? 'PENDING',
      amountFcfa: dto.amountFcfa ?? quote?.amountFcfa,
      amountUsdt: gross,
      exchangeRateApplied:
          dto.exchangeRateApplied ?? quote?.exchangeRateApplied,
      grossUsdt: gross,
      commissionUsdt: dto.commissionUsdt ?? quote?.commissionUsdt,
      commissionFcfa: quote?.commissionFcfa,
      networkFeeUsdt: dto.networkFeeUsdt ?? quote?.networkFeeUsdt,
      netUsdt: dto.netUsdt ?? quote?.netUsdt,
      networkCode: dto.cryptoNetworkCode ?? quote?.cryptoNetworkCode,
      networkDisplayName: networkDisplayName,
      phoneNumber: phoneOverride,
      operatorName: dto.payerOperator,
      receptionAddress: dto.receptionAddress,
      expiresAt: dto.expiresAt,
      createdAt: dto.createdAt,
    );
  }

  factory TrackingSnapshot.fromM2cStatus(
    MobileMoneyToCryptoStatusDto dto, {
    TrackingSnapshot? previous,
  }) {
    final net = dto.netUsdt ?? previous?.netUsdt;
    return TrackingSnapshot(
      reference: dto.reference ?? previous?.reference ?? '',
      flow: TrackingFlow.mobileMoneyToCrypto,
      status: dto.status ?? previous?.status ?? 'PENDING',
      amountFcfa: dto.amountFcfa ?? previous?.amountFcfa,
      amountUsdt: previous?.amountUsdt ?? net,
      exchangeRateApplied: previous?.exchangeRateApplied,
      grossUsdt: previous?.grossUsdt,
      commissionUsdt: previous?.commissionUsdt,
      commissionFcfa: previous?.commissionFcfa,
      networkFeeUsdt: previous?.networkFeeUsdt,
      netUsdt: net,
      networkCode: dto.cryptoNetworkCode ?? previous?.networkCode,
      networkDisplayName: previous?.networkDisplayName,
      phoneNumber: previous?.phoneNumber,
      operatorName: previous?.operatorName,
      receptionAddress: dto.receptionAddress ?? previous?.receptionAddress,
      onChainTxHash: dto.onChainTxHash ?? previous?.onChainTxHash,
      explorerUrl: dto.explorerUrl ?? previous?.explorerUrl,
      failureReason: previous?.failureReason,
      message: dto.message ?? previous?.message,
      expiresAt: dto.expiresAt ?? previous?.expiresAt,
      completedAt: dto.completedAt ?? previous?.completedAt,
      createdAt: dto.createdAt ?? previous?.createdAt,
    );
  }
}
