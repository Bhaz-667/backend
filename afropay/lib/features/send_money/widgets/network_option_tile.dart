import 'package:flutter/material.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/models/api_models.dart';
import '../../../../core/utils/formatters.dart';

class NetworkOptionTile extends StatelessWidget {
  final CryptoNetworkDto network;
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
    final s = context.s;
    final code = network.networkCode;
    final isTrc20 = code == 'USDT_TRC20';
    final accent = isTrc20 ? Colors.red : Colors.amber[800] ?? Colors.amber;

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
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(
              isSelected ? Icons.radio_button_checked : Icons.radio_button_off,
              color: isSelected ? AppColors.primary : AppColors.textSecondary,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    network.label,
                    style: const TextStyle(
                      fontWeight: FontWeight.w700,
                      fontSize: 15,
                      color: AppColors.textPrimary,
                    ),
                  ),
                  if (network.estimatedNetworkFee != null) ...[
                    const SizedBox(height: 4),
                    Text(
                      s.t('send.networkFee', {
                        'fee': formatRate(network.estimatedNetworkFee),
                      }),
                      style: const TextStyle(
                        color: AppColors.textSecondary,
                        fontSize: 12,
                      ),
                    ),
                  ],
                  if (network.minAmountFcfa != null &&
                      network.maxAmountFcfa != null) ...[
                    const SizedBox(height: 2),
                    Text(
                      s.t('send.networkRange', {
                        'min': formatFcfa(network.minAmountFcfa),
                        'max': formatFcfa(network.maxAmountFcfa),
                      }),
                      style: const TextStyle(
                        color: AppColors.textSecondary,
                        fontSize: 11,
                      ),
                    ),
                  ],
                ],
              ),
            ),
            const SizedBox(width: 8),
            CircleAvatar(
              radius: 14,
              backgroundColor: accent.withValues(alpha: 0.12),
              child: Text(
                isTrc20 ? 'T' : 'B',
                style: TextStyle(
                  color: accent,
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
