import 'package:flutter/material.dart';
import '../../../../l10n/app_localizations.dart';

/// Pay Bills est "en cours de développement" selon le cahier des charges :
/// pas d'écran dédié pour l'instant, juste ce pop-up d'information.
void showComingSoonDialog(BuildContext context) {
  final l10n = AppLocalizations.of(context)!;
  showDialog(
    context: context,
    builder: (context) => AlertDialog(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      title: Text(l10n.comingSoonTitle),
      content: Text(l10n.comingSoonMessage),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: Text(l10n.ok),
        ),
      ],
    ),
  );
}