import 'package:flutter/material.dart';
import '../constants/app_colors.dart';
import 'language_switch.dart';

class KalosHeader extends StatelessWidget {
  final Locale currentLocale;
  final ValueChanged<Locale> onLocaleChanged;

  const KalosHeader({
    super.key,
    required this.currentLocale,
    required this.onLocaleChanged,
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          const Text(
            'KALOS',
            style: TextStyle(
              fontSize: 22,
              fontWeight: FontWeight.w800,
              color: AppColors.primary,
              letterSpacing: 0.5,
            ),
          ),
          LanguageSwitch(
            currentLocale: currentLocale,
            onChanged: onLocaleChanged,
          ),
        ],
      ),
    );
  }
}