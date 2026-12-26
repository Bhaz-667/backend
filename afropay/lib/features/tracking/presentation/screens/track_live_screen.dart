import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:qr_flutter/qr_flutter.dart';

import '../../../../core/config/app_config.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/models/tracking_models.dart';
import '../../../../core/network/api_client.dart';
import '../../../../core/utils/formatters.dart';
import '../../../../core/widgets/app_card.dart';
import '../../../../core/widgets/detail_row.dart';

class TrackLiveScreen extends StatefulWidget {
  final String reference;
  final String? flow;
  final TrackingSnapshot? initialSnapshot;

  const TrackLiveScreen({
    super.key,
    required this.reference,
    this.flow,
    this.initialSnapshot,
  });

  @override
  State<TrackLiveScreen> createState() => _TrackLiveScreenState();
}

class _TrackLiveScreenState extends State<TrackLiveScreen> {
  static const Duration _pollInterval = Duration(seconds: 5);
  static const Duration _manualRefreshCooldown = Duration(seconds: 5);

  late final ApiClient _api;

  TrackingSnapshot? _snapshot;
  bool _loading = false;
  ApiException? _loadError;
  ApiException? _pollError;

  bool _refreshing = false;
  bool _refreshLocked = false;
  bool _simulating = false;
  bool _fetchInFlight = false;

  Timer? _pollTimer;
  Timer? _refreshLockTimer;

  String get _reference {
    final value = _snapshot?.reference;
    if (value != null && value.isNotEmpty) return value;
    return widget.reference;
  }

  @override
  void initState() {
    super.initState();
    _api = ApiClient();
    final initial = widget.initialSnapshot;
    if (initial != null) {
      _snapshot = initial;
      if (!initial.isTerminal) {
        _startPolling();
      }
    } else {
      _loading = true;
      _loadInitial();
    }
  }

  @override
  void dispose() {
    _stopPolling();
    _refreshLockTimer?.cancel();
    _api.close();
    super.dispose();
  }

  void _startPolling() {
    _pollTimer?.cancel();
    _pollTimer = Timer.periodic(_pollInterval, (_) {
      final snapshot = _snapshot;
      if (snapshot == null || snapshot.isTerminal) {
        _stopPolling();
        return;
      }
      _refreshStatus();
    });
  }

  void _stopPolling() {
    _pollTimer?.cancel();
    _pollTimer = null;
  }

  Future<void> _loadInitial() async {
    if (mounted) {
      setState(() {
        _loading = true;
        _loadError = null;
        _pollError = null;
      });
    }
    try {
      TrackingSnapshot snapshot;
      final flow = widget.flow;
      if (flow == 'c2m') {
        final dto = await _api.getCryptoToMobileMoneyStatus(widget.reference);
        snapshot = TrackingSnapshot.fromC2mStatus(dto);
      } else if (flow == 'm2c') {
        final dto =
            await _api.getMobileMoneyToCryptoStatus(widget.reference);
        snapshot = TrackingSnapshot.fromM2cStatus(dto);
      } else {
        snapshot = await _api.locateTransaction(widget.reference);
      }

      if (!mounted) return;
      setState(() {
        _snapshot = snapshot;
        _loading = false;
        _loadError = null;
      });
      if (!snapshot.isTerminal) {
        _startPolling();
      }
    } on ApiException catch (e) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _loadError = e;
      });
    }
  }

  Future<bool> _refreshStatus() async {
    final current = _snapshot;
    if (current == null) return false;
    if (_fetchInFlight) return false;
    _fetchInFlight = true;
    try {
      final updated = await _api.fetchTrackingStatus(current);
      if (!mounted) return true;
      setState(() {
        _snapshot = updated;
        _pollError = null;
      });
      if (updated.isTerminal) {
        _stopPolling();
      }
      return true;
    } on ApiException catch (e) {
      if (!mounted) return false;
      setState(() => _pollError = e);
      return false;
    } finally {
      _fetchInFlight = false;
    }
  }

  Future<void> _manualRefresh() async {
    final snapshot = _snapshot;
    if (snapshot == null || _refreshLocked || _refreshing) return;
    if (snapshot.isTerminal) return;

    setState(() {
      _refreshLocked = true;
      _refreshing = true;
      _pollError = null;
    });

    _refreshLockTimer?.cancel();
    _refreshLockTimer = Timer(_manualRefreshCooldown, () {
      if (!mounted) return;
      setState(() => _refreshLocked = false);
    });

    await _refreshStatus();
    if (!mounted) return;
    setState(() => _refreshing = false);
  }

  bool get _showMockButtons {
    if (!AppConfig.demoMockEnabled) return false;
    final snapshot = _snapshot;
    if (snapshot == null || snapshot.isTerminal) return false;
    if (snapshot.isCryptoToMobileMoney) {
      return snapshot.status == 'PAYMENT_PROCESSING';
    }
    return snapshot.status == 'AWAITING_MOBILE_MONEY_PAYMENT' ||
        snapshot.status == 'MOBILE_MONEY_PAYMENT_DETECTED';
  }

  Future<void> _simulate(bool success) async {
    final snapshot = _snapshot;
    if (snapshot == null || _simulating) return;
    final s = context.sRead;

    setState(() => _simulating = true);
    try {
      if (snapshot.isCryptoToMobileMoney) {
        await _api.confirmMockPayout(snapshot.reference, success);
      } else {
        await _api.confirmMockCollection(snapshot.reference, success);
      }
      if (!mounted) return;
      setState(() => _simulating = false);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(s.t('track.simulationSent'))),
      );
      await _refreshStatus();
    } on ApiException catch (e) {
      if (!mounted) return;
      setState(() => _simulating = false);
      final message =
          e.statusCode == 404 ? s.t('error.mockUnavailable') : e.friendlyMessage(s);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            s.t('track.simulationFailed', {'message': message}),
          ),
        ),
      );
    }
  }

  Future<void> _copy(String text, String confirmationKey) async {
    final s = context.sRead;
    await Clipboard.setData(ClipboardData(text: text));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(s.t(confirmationKey))),
    );
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;

    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.background,
        surfaceTintColor: Colors.transparent,
        title: Text(
          s.t('track.liveTitle'),
          style: const TextStyle(
            color: AppColors.textPrimary,
            fontSize: 18,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      body: SafeArea(child: _buildBody(context)),
    );
  }

  Widget _buildBody(BuildContext context) {
    final s = context.s;
    final snapshot = _snapshot;

    if (_loading && snapshot == null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const CircularProgressIndicator(),
            const SizedBox(height: 14),
            Text(
              s.t('track.loading'),
              style: const TextStyle(
                color: AppColors.textSecondary,
                fontSize: 13,
              ),
            ),
          ],
        ),
      );
    }

    if (_loadError != null && snapshot == null) {
      return SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: AppCard(
          borderColor: Colors.red.shade200,
          color: const Color(0xFFFFF5F5),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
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
                          s.t('track.loadError'),
                          style: const TextStyle(
                            color: Colors.red,
                            fontSize: 13,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          _loadError!.friendlyMessage(s),
                          style: const TextStyle(
                            color: AppColors.textSecondary,
                            fontSize: 12,
                            height: 1.4,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              TextButton(
                onPressed: _loadInitial,
                child: Text(s.t('common.retry')),
              ),
            ],
          ),
        ),
      );
    }

    if (snapshot == null) {
      return const SizedBox.shrink();
    }

    return RefreshIndicator(
      onRefresh: () async {
        if (_refreshLocked || _refreshing) return;
        await _manualRefresh();
      },
      child: SingleChildScrollView(
        physics: const AlwaysScrollableScrollPhysics(),
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            _ReferenceCard(
              reference: _reference,
              onCopy: () => _copy(_reference, 'track.referenceCopied'),
            ),
            const SizedBox(height: 16),
            _buildStatusCard(context, snapshot),
            const SizedBox(height: 16),
            if (_shouldShowDepositCard(snapshot))
              Padding(
                padding: const EdgeInsets.only(bottom: 16),
                child: _DepositCard(
                  snapshot: snapshot,
                  onCopyAddress: () => _copy(
                    snapshot.depositAddress!,
                    'track.addressCopied',
                  ),
                ),
              ),
            if (!snapshot.isCryptoToMobileMoney &&
                (snapshot.receptionAddress?.trim().isNotEmpty ?? false))
              Padding(
                padding: const EdgeInsets.only(bottom: 16),
                child: _ReceptionCard(
                  snapshot: snapshot,
                  onCopyAddress: () => _copy(
                    snapshot.receptionAddress!,
                    'track.addressCopied',
                  ),
                  onCopyHash: () => _copy(
                    snapshot.onChainTxHash!,
                    'track.addressCopied',
                  ),
                ),
              ),
            _buildDetailsCard(context, snapshot),
            if ((snapshot.failureReason?.trim().isNotEmpty ?? false) ||
                (snapshot.message?.trim().isNotEmpty ?? false)) ...[
              const SizedBox(height: 16),
              _buildNoticeCard(context, snapshot),
            ],
            if (_showMockButtons) ...[
              const SizedBox(height: 18),
              _buildDemoSection(context, snapshot),
            ],
          ],
        ),
      ),
    );
  }

  bool _shouldShowDepositCard(TrackingSnapshot snapshot) {
    if (!snapshot.isCryptoToMobileMoney) return false;
    if (snapshot.depositAddress == null ||
        snapshot.depositAddress!.trim().isEmpty) {
      return false;
    }
    return snapshot.status == 'PENDING' ||
        snapshot.status == 'AWAITING_DEPOSIT';
  }

  Widget _buildStatusCard(BuildContext context, TrackingSnapshot snapshot) {
    final s = context.s;
    final color = _statusColor(snapshot.status);
    final canRefresh = !snapshot.isTerminal && !_refreshLocked && !_refreshing;

    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  s.t('track.status'),
                  style: const TextStyle(
                    color: AppColors.textSecondary,
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              _StatusBadge(
                label: s.statusLabel(snapshot.status),
                color: color,
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: Text(
                  snapshot.isTerminal
                      ? s.t('track.terminalNote')
                      : s.t('track.autoRefresh'),
                  style: const TextStyle(
                    color: AppColors.textSecondary,
                    fontSize: 12,
                    height: 1.35,
                  ),
                ),
              ),
              const SizedBox(width: 10),
              OutlinedButton.icon(
                onPressed: canRefresh ? _manualRefresh : null,
                icon: _refreshing
                    ? const SizedBox(
                        width: 14,
                        height: 14,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : const Icon(Icons.refresh_rounded, size: 18),
                label: Text(
                  _refreshing
                      ? s.t('track.refreshing')
                      : s.t('track.refresh'),
                  style: const TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                style: OutlinedButton.styleFrom(
                  foregroundColor: AppColors.primary,
                  side: const BorderSide(color: AppColors.border),
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 10,
                  ),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(10),
                  ),
                ),
              ),
            ],
          ),
          if (_pollError != null) ...[
            const SizedBox(height: 10),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.all(10),
              decoration: BoxDecoration(
                color: const Color(0xFFFFF5F5),
                borderRadius: BorderRadius.circular(10),
                border: Border.all(color: Colors.red.shade100),
              ),
              child: Text(
                s.t('track.pollError', {
                  'message': _pollError!.friendlyMessage(s),
                }),
                style: const TextStyle(
                  color: Colors.red,
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  height: 1.35,
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }

  Widget _buildDetailsCard(BuildContext context, TrackingSnapshot snapshot) {
    final s = context.s;
    final locale = context.language.code;
    final rows = <Widget>[];

    void addRow(String label, String value, {bool emphasize = false}) {
      rows.add(
        DetailRow(label: label, value: value, emphasize: emphasize),
      );
    }

    addRow(
      s.t('track.direction'),
      snapshot.isCryptoToMobileMoney
          ? s.t('track.directionC2M')
          : s.t('track.directionM2C'),
      emphasize: true,
    );

    if (snapshot.amountFcfa != null) {
      addRow(
        s.t('track.amountFcfa'),
        formatFcfa(snapshot.amountFcfa, locale: locale),
      );
    }

    if (snapshot.isCryptoToMobileMoney) {
      if (snapshot.amountUsdt != null) {
        addRow(
          s.t('track.amountUsdt'),
          formatUsdt(snapshot.amountUsdt, locale: locale),
        );
      }
    } else {
      if (snapshot.grossUsdt != null) {
        addRow(
          s.t('track.grossUsdt'),
          formatUsdt(snapshot.grossUsdt, locale: locale),
        );
      }
      if (snapshot.netUsdt != null) {
        addRow(
          s.t('track.netUsdt'),
          formatUsdt(snapshot.netUsdt, locale: locale),
          emphasize: true,
        );
      }
    }

    if (snapshot.exchangeRateApplied != null) {
      addRow(
        s.t('track.exchangeRate'),
        s.t('send.rateValue', {
          'rate': formatRate(
            snapshot.exchangeRateApplied,
            locale: locale,
          ),
        }),
      );
    }

    if (snapshot.isCryptoToMobileMoney) {
      if (snapshot.estimatedNetworkFee != null) {
        addRow(
          s.t('track.estimatedNetworkFee'),
          formatUsdt(snapshot.estimatedNetworkFee, locale: locale),
        );
      }
      if (snapshot.commissionFcfa != null) {
        addRow(
          s.t('track.commission'),
          formatFcfa(snapshot.commissionFcfa, locale: locale),
        );
      }
      if (snapshot.netPayoutFcfa != null) {
        addRow(
          s.t('track.netPayout'),
          formatFcfa(snapshot.netPayoutFcfa, locale: locale),
          emphasize: true,
        );
      }
    } else {
      if (snapshot.commissionUsdt != null) {
        addRow(
          s.t('track.commission'),
          formatUsdt(snapshot.commissionUsdt, locale: locale),
        );
      }
      if (snapshot.commissionFcfa != null) {
        addRow(
          s.t('m2c.commissionFcfa'),
          formatFcfa(snapshot.commissionFcfa, locale: locale),
        );
      }
      if (snapshot.networkFeeUsdt != null) {
        addRow(
          s.t('track.estimatedNetworkFee'),
          formatUsdt(snapshot.networkFeeUsdt, locale: locale),
        );
      }
    }

    final networkName = snapshot.resolvedNetworkName;
    if (networkName != null && networkName.isNotEmpty) {
      addRow(s.t('track.network'), networkName);
    }
    if (snapshot.phoneNumber?.trim().isNotEmpty ?? false) {
      addRow(s.t('track.phone'), snapshot.phoneNumber!.trim());
    }
    if (snapshot.operatorName?.trim().isNotEmpty ?? false) {
      addRow(s.t('track.operator'), snapshot.operatorName!.trim());
    }

    if (snapshot.isCryptoToMobileMoney &&
        (snapshot.onChainTxHash?.trim().isNotEmpty ?? false)) {
      addRow(s.t('track.onChainTxHash'), snapshot.onChainTxHash!.trim());
    }
    if (!snapshot.isCryptoToMobileMoney &&
        !(snapshot.receptionAddress?.trim().isNotEmpty ?? false) &&
        (snapshot.onChainTxHash?.trim().isNotEmpty ?? false)) {
      addRow(s.t('track.payoutReference'), snapshot.onChainTxHash!.trim());
    }

    if (snapshot.currentConfirmations != null ||
        snapshot.requiredConfirmations != null) {
      if (snapshot.currentConfirmations != null &&
          snapshot.requiredConfirmations != null) {
        addRow(
          s.t('track.currentConfirmations'),
          '${snapshot.currentConfirmations} / ${snapshot.requiredConfirmations}',
        );
      } else if (snapshot.requiredConfirmations != null) {
        addRow(
          s.t('track.requiredConfirmations'),
          '${snapshot.requiredConfirmations}',
        );
      } else if (snapshot.currentConfirmations != null) {
        addRow(
          s.t('track.currentConfirmations'),
          '${snapshot.currentConfirmations}',
        );
      }
    }

    if (snapshot.createdAt != null) {
      addRow(s.t('track.createdAt'), formatDateTime(snapshot.createdAt));
    }
    if (snapshot.expiresAt != null) {
      addRow(s.t('track.expiresAt'), formatDateTime(snapshot.expiresAt));
    }
    if (snapshot.completedAt != null) {
      addRow(s.t('track.completedAt'), formatDateTime(snapshot.completedAt));
    }

    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            s.t('track.detailsTitle'),
            style: const TextStyle(
              color: AppColors.textPrimary,
              fontSize: 14,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 6),
          ...rows,
        ],
      ),
    );
  }

  Widget _buildNoticeCard(BuildContext context, TrackingSnapshot snapshot) {
    final s = context.s;
    final isFailure = snapshot.status == 'FAILED' ||
        snapshot.status == 'CANCELLED' ||
        snapshot.status == 'EXPIRED';
    final failureReason = snapshot.failureReason?.trim();
    final message = snapshot.message?.trim();

    return AppCard(
      color: isFailure ? const Color(0xFFFFF5F5) : AppColors.surface,
      borderColor: isFailure ? Colors.red.shade200 : AppColors.border,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          if (failureReason != null && failureReason.isNotEmpty)
            Padding(
              padding: const EdgeInsets.only(bottom: 6),
              child: Text(
                '${s.t('track.failureReason')} : $failureReason',
                style: const TextStyle(
                  color: Colors.red,
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                  height: 1.4,
                ),
              ),
            ),
          if (message != null && message.isNotEmpty)
            Text(
              message,
              style: TextStyle(
                color: isFailure ? Colors.red : AppColors.textSecondary,
                fontSize: 13,
                fontWeight: FontWeight.w600,
                height: 1.4,
              ),
            ),
        ],
      ),
    );
  }

  Widget _buildDemoSection(BuildContext context, TrackingSnapshot snapshot) {
    final s = context.s;
    final disabled = _simulating;

    return Opacity(
      opacity: 0.92,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(
                Icons.science_outlined,
                size: 14,
                color: AppColors.textSecondary,
              ),
              const SizedBox(width: 6),
              Text(
                s.t('track.demoSection'),
                style: const TextStyle(
                  color: AppColors.textSecondary,
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: disabled ? null : () => _simulate(true),
                  icon: const Icon(Icons.check_circle_outline, size: 16),
                  label: Text(
                    s.t('track.simulateSuccess'),
                    style: const TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                    ),
                    maxLines: 2,
                    textAlign: TextAlign.center,
                  ),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: AppColors.accent,
                    side: BorderSide(
                      color: AppColors.accent.withValues(alpha: 0.45),
                    ),
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 10,
                    ),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10),
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: disabled ? null : () => _simulate(false),
                  icon: const Icon(Icons.cancel_outlined, size: 16),
                  label: Text(
                    s.t('track.simulateFailure'),
                    style: const TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                    ),
                    maxLines: 2,
                    textAlign: TextAlign.center,
                  ),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: const Color(0xFFDC2626),
                    side: const BorderSide(color: Color(0xFFFCA5A5)),
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 10,
                    ),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

Color _statusColor(String status) {
  switch (status) {
    case 'COMPLETED':
      return AppColors.accent;
    case 'REFUNDED':
      return const Color(0xFF7C3AED);
    case 'FAILED':
    case 'CANCELLED':
      return const Color(0xFFDC2626);
    case 'EXPIRED':
      return const Color(0xFF6B7280);
    case 'PENDING':
    case 'AWAITING_DEPOSIT':
    case 'AWAITING_MOBILE_MONEY_PAYMENT':
      return const Color(0xFFD97706);
    default:
      return const Color(0xFF2563EB);
  }
}

class _StatusBadge extends StatelessWidget {
  final String label;
  final Color color;

  const _StatusBadge({required this.label, required this.color});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.12),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: color.withValues(alpha: 0.35)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 8,
            height: 8,
            decoration: BoxDecoration(color: color, shape: BoxShape.circle),
          ),
          const SizedBox(width: 6),
          Text(
            label,
            style: TextStyle(
              color: color,
              fontSize: 12,
              fontWeight: FontWeight.w700,
            ),
          ),
        ],
      ),
    );
  }
}

class _ReferenceCard extends StatelessWidget {
  final String reference;
  final VoidCallback onCopy;

  const _ReferenceCard({
    required this.reference,
    required this.onCopy,
  });

  @override
  Widget build(BuildContext context) {
    final s = context.s;

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          colors: [AppColors.primary, Color(0xFF123A63)],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(18),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            s.t('track.referenceCardTitle'),
            style: const TextStyle(
              color: Colors.white70,
              fontSize: 12,
              fontWeight: FontWeight.w600,
              letterSpacing: 0.4,
            ),
          ),
          const SizedBox(height: 6),
          SelectableText(
            reference,
            style: const TextStyle(
              color: Colors.white,
              fontSize: 26,
              fontWeight: FontWeight.w800,
              letterSpacing: 1.6,
            ),
          ),
          const SizedBox(height: 14),
          SizedBox(
            width: double.infinity,
            height: 46,
            child: ElevatedButton.icon(
              onPressed: onCopy,
              icon: const Icon(Icons.copy_rounded, size: 18),
              label: Text(
                s.t('track.copyReference'),
                style: const TextStyle(
                  fontSize: 14,
                  fontWeight: FontWeight.w700,
                ),
              ),
              style: ElevatedButton.styleFrom(
                backgroundColor: Colors.white,
                foregroundColor: AppColors.primary,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(12),
                ),
              ),
            ),
          ),
          const SizedBox(height: 12),
          Text(
            s.t('track.referenceAdvice'),
            style: const TextStyle(
              color: Colors.white70,
              fontSize: 12,
              height: 1.4,
            ),
          ),
        ],
      ),
    );
  }
}

class _DepositCard extends StatelessWidget {
  final TrackingSnapshot snapshot;
  final VoidCallback onCopyAddress;

  const _DepositCard({
    required this.snapshot,
    required this.onCopyAddress,
  });

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final locale = context.language.code;
    final address = snapshot.depositAddress!.trim();
    final amountText = snapshot.amountUsdt != null
        ? formatDecimalValue(
            snapshot.amountUsdt,
            locale: locale,
            minFraction: 2,
            maxFraction: 6,
          )
        : '—';

    return AppCard(
      borderColor: AppColors.primary.withValues(alpha: 0.25),
      color: const Color(0xFFF7FAFD),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(
                Icons.qr_code_2_rounded,
                color: AppColors.primary,
                size: 20,
              ),
              const SizedBox(width: 8),
              Expanded(
                child: Text(
                  s.t('track.depositTitle'),
                  style: const TextStyle(
                    color: AppColors.textPrimary,
                    fontSize: 14,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          Text(
            s.t('track.depositInstruction', {'amount': amountText}),
            style: const TextStyle(
              color: AppColors.textSecondary,
              fontSize: 12,
              height: 1.45,
            ),
          ),
          const SizedBox(height: 12),
          Text(
            s.t('track.depositAddress'),
            style: const TextStyle(
              color: AppColors.textSecondary,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
          const SizedBox(height: 6),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: AppColors.border),
            ),
            child: SelectableText(
              address,
              style: const TextStyle(
                color: AppColors.textPrimary,
                fontSize: 13,
                fontWeight: FontWeight.w600,
                height: 1.4,
              ),
            ),
          ),
          const SizedBox(height: 10),
          SizedBox(
            width: double.infinity,
            height: 44,
            child: OutlinedButton.icon(
              onPressed: onCopyAddress,
              icon: const Icon(Icons.copy_rounded, size: 17),
              label: Text(
                s.t('track.copyAddress'),
                style: const TextStyle(
                  fontSize: 13,
                  fontWeight: FontWeight.w700,
                ),
              ),
              style: OutlinedButton.styleFrom(
                foregroundColor: AppColors.primary,
                side: const BorderSide(color: AppColors.border),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(11),
                ),
              ),
            ),
          ),
          const SizedBox(height: 14),
          Center(
            child: Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(14),
                border: Border.all(color: AppColors.border),
              ),
              child: QrImageView(
                data: address,
                version: QrVersions.auto,
                size: 170,
                backgroundColor: Colors.white,
              ),
            ),
          ),
          const SizedBox(height: 8),
          DetailRow(
            label: s.t('track.exactAmount'),
            value: formatUsdt(snapshot.amountUsdt, locale: locale),
            emphasize: true,
          ),
          if (snapshot.requiredConfirmations != null)
            DetailRow(
              label: s.t('track.requiredConfirmations'),
              value: '${snapshot.requiredConfirmations}',
            ),
        ],
      ),
    );
  }
}

class _ReceptionCard extends StatelessWidget {
  final TrackingSnapshot snapshot;
  final VoidCallback onCopyAddress;
  final VoidCallback onCopyHash;

  const _ReceptionCard({
    required this.snapshot,
    required this.onCopyAddress,
    required this.onCopyHash,
  });

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final address = snapshot.receptionAddress!.trim();
    final hash = snapshot.onChainTxHash?.trim();
    final explorerUrl = snapshot.explorerUrl?.trim();

    return AppCard(
      borderColor: AppColors.accent.withValues(alpha: 0.35),
      color: const Color(0xFFF6FCF9),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(
                Icons.account_balance_wallet_outlined,
                color: AppColors.accent,
                size: 20,
              ),
              const SizedBox(width: 8),
              Expanded(
                child: Text(
                  s.t('track.receptionAddress'),
                  style: const TextStyle(
                    color: AppColors.textPrimary,
                    fontSize: 14,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            s.t('track.receptionAddressHint'),
            style: const TextStyle(
              color: AppColors.textSecondary,
              fontSize: 12,
              height: 1.4,
            ),
          ),
          const SizedBox(height: 10),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: AppColors.border),
            ),
            child: SelectableText(
              address,
              style: const TextStyle(
                color: AppColors.textPrimary,
                fontSize: 13,
                fontWeight: FontWeight.w600,
                height: 1.4,
              ),
            ),
          ),
          const SizedBox(height: 10),
          SizedBox(
            width: double.infinity,
            height: 44,
            child: OutlinedButton.icon(
              onPressed: onCopyAddress,
              icon: const Icon(Icons.copy_rounded, size: 17),
              label: Text(
                s.t('track.copyAddress'),
                style: const TextStyle(
                  fontSize: 13,
                  fontWeight: FontWeight.w700,
                ),
              ),
              style: OutlinedButton.styleFrom(
                foregroundColor: AppColors.primary,
                side: const BorderSide(color: AppColors.border),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(11),
                ),
              ),
            ),
          ),
          if (hash != null && hash.isNotEmpty) ...[
            const SizedBox(height: 10),
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        s.t('track.payoutReference'),
                        style: const TextStyle(
                          color: AppColors.textSecondary,
                          fontSize: 11,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                      const SizedBox(height: 2),
                      SelectableText(
                        hash,
                        style: const TextStyle(
                          color: AppColors.textPrimary,
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                          height: 1.35,
                        ),
                      ),
                    ],
                  ),
                ),
                IconButton(
                  onPressed: onCopyHash,
                  icon: const Icon(
                    Icons.copy_rounded,
                    size: 17,
                    color: AppColors.textSecondary,
                  ),
                  tooltip: s.t('common.copy'),
                ),
              ],
            ),
          ],
          if (explorerUrl != null && explorerUrl.isNotEmpty) ...[
            const SizedBox(height: 6),
            Text(
              '${s.t('track.explorerUrl')} : $explorerUrl',
              style: const TextStyle(
                color: AppColors.primary,
                fontSize: 12,
                fontWeight: FontWeight.w600,
                height: 1.35,
              ),
            ),
          ],
        ],
      ),
    );
  }
}
