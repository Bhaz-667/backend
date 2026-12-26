import 'package:flutter/material.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/widgets/app_card.dart';
import '../../../../core/widgets/detail_row.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/utils/formatters.dart';

class TransactionSummaryCard extends StatelessWidget {
  final int amountFcfa;
  final String phone;
  final String networkLabel;

  const TransactionSummaryCard({
    super.key,
    required this.amountFcfa,
    required this.phone,
    required this.networkLabel,
  });

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            s.t('send.summaryTitle'),
            style: const TextStyle(
              color: AppColors.textPrimary,
              fontSize: 14,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 8),
          DetailRow(
            label: s.t('send.amountToSend'),
            value: formatFcfa(amountFcfa),
            emphasize: true,
          ),
          const Divider(height: 16, color: AppColors.border),
          DetailRow(
            label: s.t('send.recipientPhone'),
            value: phone,
          ),
          const Divider(height: 16, color: AppColors.border),
          DetailRow(
            label: s.t('send.selectedNetwork'),
            value: networkLabel,
          ),
        ],
      ),
    );
  }
}
