import 'package:flutter/material.dart';
import '../constants/app_colors.dart';

/// Petit toggle textuel FR/EN. Pas de dropdown : sur un header minimaliste,
/// deux libellés cliquables avec un état actif suffisent et évitent
/// d'ouvrir un menu pour une action aussi fréquente.
class LanguageSwitch extends StatelessWidget {
  final Locale currentLocale;
  final ValueChanged<Locale> onChanged;

  const LanguageSwitch({
    super.key,
    required this.currentLocale,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        _langLabel(context, 'FR', const Locale('fr')),
        const SizedBox(width: 6),
        Text('/', style: TextStyle(color: AppColors.border)),
        const SizedBox(width: 6),
        _langLabel(context, 'EN', const Locale('en')),
      ],
    );
  }

  Widget _langLabel(BuildContext context, String label, Locale locale) {
    final isActive = currentLocale.languageCode == locale.languageCode;
    return GestureDetector(
      onTap: () => onChanged(locale),
      child: Text(
        label,
        style: TextStyle(
          fontWeight: isActive ? FontWeight.w700 : FontWeight.w400,
          color: isActive ? AppColors.primary : AppColors.textSecondary,
        ),
      ),
    );
  }
}