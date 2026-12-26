import 'package:flutter/material.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/constants/brand_assets.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/widgets/app_card.dart';
import '../widgets/info_page_scaffold.dart';

class AboutScreen extends StatelessWidget {
  const AboutScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final s = context.s;

    return InfoPageScaffold(
      title: s.t('about.title'),
      children: [
        Center(
          child: Image.asset(
            BrandAssets.appIconForeground,
            height: 64,
            fit: BoxFit.contain,
            semanticLabel: 'AfroPay',
          ),
        ),
        const SizedBox(height: 12),
        AppCard(
          child: Text(
            s.t('about.intro'),
            style: const TextStyle(
              color: AppColors.textPrimary,
              fontSize: 14,
              height: 1.5,
            ),
          ),
        ),
        const SizedBox(height: 16),
        _FlowCard(
          icon: Icons.send_rounded,
          color: AppColors.primary,
          title: s.t('about.flow1Title'),
          text: s.t('about.flow1Text'),
        ),
        const SizedBox(height: 12),
        _FlowCard(
          icon: Icons.currency_exchange_rounded,
          color: AppColors.accent,
          title: s.t('about.flow2Title'),
          text: s.t('about.flow2Text'),
        ),
      ],
    );
  }
}

class _FlowCard extends StatelessWidget {
  final IconData icon;
  final Color color;
  final String title;
  final String text;

  const _FlowCard({
    required this.icon,
    required this.color,
    required this.title,
    required this.text,
  });

  @override
  Widget build(BuildContext context) {
    return AppCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: color.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Icon(icon, color: color, size: 18),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Text(
                  title,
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
            text,
            style: const TextStyle(
              color: AppColors.textSecondary,
              fontSize: 13,
              height: 1.45,
            ),
          ),
        ],
      ),
    );
  }
}
