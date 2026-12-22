import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'core/routes/app_router.dart';
import 'core/theme/app_theme.dart';
import 'l10n/app_localizations.dart';

void main() {
  runApp(const KalosApp());
}

class KalosApp extends StatelessWidget {
  const KalosApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      title: 'KALOS',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,

      // i18n FR/EN
      localizationsDelegates: const [
        AppLocalizations.delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      supportedLocales: const [
        Locale('fr'),
        Locale('en'),
      ],

      // Navigation sans bottom bar : go_router pilote tout
      routerConfig: AppRouter.router,
    );
  }
}