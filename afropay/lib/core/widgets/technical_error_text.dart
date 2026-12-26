import 'package:flutter/material.dart';

import '../constants/app_colors.dart';

/// Affiche un diagnostic technique concis (code HTTP, exception, URL).
class TechnicalErrorText extends StatelessWidget {
  final String text;

  const TechnicalErrorText(this.text, {super.key});

  @override
  Widget build(BuildContext context) {
    final value = text.trim();
    if (value.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(top: 4),
      child: SelectableText(
        value,
        maxLines: 4,
        style: const TextStyle(
          color: AppColors.textSecondary,
          fontSize: 10.5,
          height: 1.35,
          fontFamily: 'monospace',
        ),
      ),
    );
  }
}
