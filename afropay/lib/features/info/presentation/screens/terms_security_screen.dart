import 'package:flutter/material.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/widgets/app_card.dart';
import '../widgets/info_page_scaffold.dart';

class TermsSecurityScreen extends StatelessWidget {
  const TermsSecurityScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final sections = [
      (
        Icons.person_off_outlined,
        'terms.noAccountTitle',
        'terms.noAccountText',
      ),
      (
        Icons.verified_user_outlined,
        'terms.addressTitle',
        'terms.addressText',
      ),
      (
        Icons.fingerprint_rounded,
        'terms.idempotencyTitle',
        'terms.idempotencyText',
      ),
      (
        Icons.receipt_long_outlined,
        'terms.traceabilityTitle',
        'terms.traceabilityText',
      ),
    ];

    return InfoPageScaffold(
      title: s.t('terms.title'),
      children: [
        for (var i = 0; i < sections.length; i++) ...[
          AppCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Container(
                      padding: const EdgeInsets.all(8),
                      decoration: BoxDecoration(
                        color: AppColors.primary.withValues(alpha: 0.08),
                        borderRadius: BorderRadius.circular(10),
                      ),
                      child: Icon(
                        sections[i].$1,
                        size: 18,
                        color: AppColors.primary,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Text(
                        s.t(sections[i].$2),
                        style: const TextStyle(
                          color: AppColors.textPrimary,
                          fontSize: 14,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                Text(
                  s.t(sections[i].$3),
                  style: const TextStyle(
                    color: AppColors.textSecondary,
                    fontSize: 13,
                    height: 1.5,
                  ),
                ),
              ],
            ),
          ),
          if (i != sections.length - 1) const SizedBox(height: 12),
        ],
      ],
    );
  }
}
