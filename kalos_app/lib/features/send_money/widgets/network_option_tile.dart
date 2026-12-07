import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';
import 'package:kalos_app/features/send_money/data/models/send_money_data.dart';

class NetworkOptionTile extends StatelessWidget {
  final UsdtNetwork network;
  final bool isSelected;
  final VoidCallback onTap;

  const NetworkOptionTile({
    super.key,
    required this.network,
    required this.isSelected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final isTrc20 = network == UsdtNetwork.trc20;
    return InkWell(
      borderRadius: BorderRadius.circular(14),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: AppColors.surface,
          borderRadius: BorderRadius.circular(14),
          border: Border.all(
            color: isSelected ? AppColors.primary : AppColors.border,
            width: isSelected ? 2 : 1,
          ),
        ),
        child: Row(
          children: [
            Icon(
              isSelected ? Icons.radio_button_checked : Icons.radio_button_off,
              color: isSelected ? AppColors.primary : AppColors.textSecondary,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                isTrc20 ? 'USDT-TRC20' : 'USDT-BEP20',
                style: const TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 15,
                  color: AppColors.textPrimary,
                ),
              ),
            ),
            CircleAvatar(
              radius: 14,
              backgroundColor: (isTrc20 ? Colors.red : Colors.amber).withOpacity(0.12),
              child: Text(
                isTrc20 ? 'T' : 'B',
                style: TextStyle(
                  color: isTrc20 ? Colors.red : Colors.amber[800],
                  fontWeight: FontWeight.w800,
                  fontSize: 12,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}