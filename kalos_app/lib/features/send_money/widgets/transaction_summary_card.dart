import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../../../../core/constants/app_colors.dart';
import 'package:kalos_app/features/send_money/data/models/send_money_data.dart';

class TransactionSummaryCard extends StatelessWidget {
  final SendMoneyData data;

  const TransactionSummaryCard({super.key, required this.data});

  @override
  Widget build(BuildContext context) {
    final amountFormatted = NumberFormat.decimalPattern('fr').format(data.amount);
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: AppColors.border),
      ),
      child: Column(
        children: [
          _row('Montant à envoyer', '$amountFormatted FCFA'),
          const Divider(height: 20),
          _row('Estimation', '${data.estimatedUsdt.toStringAsFixed(2)} USDT'),
          const Divider(height: 20),
          _row('Réseau choisi', data.networkLabel),
          const Divider(height: 20),
          _row('Destinataire', '${data.recipientDialCode} ${data.recipientPhone}'),
        ],
      ),
    );
  }

  Widget _row(String label, String value) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Text(label, style: const TextStyle(color: AppColors.textSecondary, fontSize: 13)),
        Text(
          value,
          style: const TextStyle(
            fontWeight: FontWeight.w700,
            color: AppColors.textPrimary,
            fontSize: 13,
          ),
        ),
      ],
    );
  }
}