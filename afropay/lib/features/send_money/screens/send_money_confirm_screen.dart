import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import 'package:kalos_app/features/send_money/presentation/controllers/send_money_scope.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/models/tracking_models.dart';
import '../../../../core/utils/formatters.dart';
import '../../../../core/widgets/app_card.dart';
import '../../../../core/widgets/detail_row.dart';
import '../../../../core/widgets/technical_error_text.dart';
import '../widgets/send_money_step_scaffold.dart';
import '../widgets/transaction_summary_card.dart';

class SendMoneyConfirmScreen extends StatefulWidget {
  const SendMoneyConfirmScreen({super.key});

  @override
  State<SendMoneyConfirmScreen> createState() => _SendMoneyConfirmScreenState();
}

class _SendMoneyConfirmScreenState extends State<SendMoneyConfirmScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      SendMoneyScope.read(context).ensureQuote();
    });
  }

  Future<void> _onInitiate() async {
    final controller = SendMoneyScope.read(context);
    final result = await controller.initiate();
    if (!mounted) return;
    if (result == null) return;

    final reference = result.reference;
    if (reference == null || reference.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(context.s.t('error.invalidResponse')),
        ),
      );
      return;
    }

    final snapshot = TrackingSnapshot.fromC2mInitiation(
      result,
      quote: controller.quote,
      phoneOverride: controller.normalizedPhone,
      networkDisplayName: controller.selectedNetwork?.displayName,
    );
    context.pushReplacement(
      '/track/${Uri.encodeComponent(reference)}?flow=c2m',
      extra: snapshot,
    );
  }

  @override
  Widget build(BuildContext context) {
    final controller = SendMoneyScope.of(context);
    final s = context.s;
    final locale = context.language.code;
    final network = controller.selectedNetwork;
    final phone = controller.normalizedPhone.isEmpty
        ? controller.recipientPhoneInput
        : controller.normalizedPhone;

    return SendMoneyStepScaffold(
      stepIndex: 3,
      stepSubtitle: s.t('send.step3Subtitle'),
      primaryButtonLabel: controller.initiating
          ? s.t('send.initiating')
          : s.t('send.initiate'),
      onPrimaryPressed: controller.canInitiate ? _onInitiate : null,
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          TransactionSummaryCard(
            amountFcfa: controller.amountFcfa,
            phone: phone,
            networkLabel: network?.label ?? '—',
          ),
          const SizedBox(height: 16),
          AppCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  s.t('send.quoteTitle'),
                  style: const TextStyle(
                    color: AppColors.textPrimary,
                    fontSize: 14,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                const SizedBox(height: 8),
                if (controller.loadingQuote)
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
                else if (controller.quoteError != null)
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        controller.quoteError!.friendlyMessage(s),
                        style: const TextStyle(
                          color: Colors.red,
                          fontSize: 13,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                      TechnicalErrorText(
                        controller.quoteError!.technicalDiagnostic,
                      ),
                      const SizedBox(height: 6),
                      TextButton(
                        onPressed: controller.retryQuoteNow,
                        child: Text(s.t('send.quoteRetry')),
                      ),
                    ],
                  )
                else if (controller.quote != null)
                  Column(
                    children: [
                      DetailRow(
                        label: s.t('send.exchangeRateApplied'),
                        value: s.t('send.rateValue', {
                          'rate': formatRate(
                            controller.quote!.exchangeRateApplied,
                            locale: locale,
                          ),
                        }),
                      ),
                      DetailRow(
                        label: s.t('send.amountUsdt'),
                        value: formatUsdt(
                          controller.quote!.amountUsdt,
                          locale: locale,
                        ),
                      ),
                      DetailRow(
                        label: s.t('send.estimatedNetworkFee'),
                        value: formatUsdt(
                          controller.quote!.estimatedNetworkFee,
                          locale: locale,
                        ),
                      ),
                      DetailRow(
                        label: s.t('send.commissionFcfa'),
                        value: formatFcfa(
                          controller.quote!.commissionFcfa,
                          locale: locale,
                        ),
                      ),
                      DetailRow(
                        label: s.t('send.netPayoutFcfa'),
                        value: formatFcfa(
                          controller.quote!.netPayoutFcfa,
                          locale: locale,
                        ),
                        emphasize: true,
                      ),
                    ],
                  )
                else
                  Text(
                    s.t('send.quoteLoading'),
                    style: const TextStyle(
                      color: AppColors.textSecondary,
                      fontSize: 13,
                    ),
                  ),
              ],
            ),
          ),
          if (controller.initiateError != null) ...[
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
                          controller.initiateError!.friendlyMessage(s),
                          style: const TextStyle(
                            color: Colors.red,
                            fontSize: 13,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        TechnicalErrorText(
                          controller.initiateError!.technicalDiagnostic,
                        ),
                        const SizedBox(height: 4),
                        TextButton(
                          onPressed:
                              controller.initiating ? null : _onInitiate,
                          style: TextButton.styleFrom(
                            padding: const EdgeInsets.symmetric(vertical: 4),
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
        ],
      ),
    );
  }
}
