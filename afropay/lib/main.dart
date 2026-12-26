import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';

import 'core/constants/app_colors.dart';
import 'core/constants/brand_assets.dart';
import 'core/localization/app_strings.dart';
import 'core/routes/app_router.dart';
import 'core/theme/app_theme.dart';
import 'l10n/app_localizations.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final localeController = LocaleController();
  runApp(AfroPayBootstrap(localeController: localeController));
}

class AfroPayBootstrap extends StatefulWidget {
  final LocaleController localeController;

  const AfroPayBootstrap({super.key, required this.localeController});

  @override
  State<AfroPayBootstrap> createState() => _AfroPayBootstrapState();
}

class _AfroPayBootstrapState extends State<AfroPayBootstrap> {
  bool _ready = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    await widget.localeController.load();
    if (!mounted) return;
    setState(() => _ready = true);
  }

  @override
  Widget build(BuildContext context) {
    if (!_ready) {
      return const _FlutterSplashScreen();
    }
    return AfroPayApp(localeController: widget.localeController);
  }
}

/// Écran de démarrage Flutter aligné sur le splash natif (#061A3A + splash_mark).
class _FlutterSplashScreen extends StatelessWidget {
  const _FlutterSplashScreen();

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'AfroPay',
      debugShowCheckedModeBanner: false,
      home: Scaffold(
        backgroundColor: AppColors.brandNavy,
        body: Center(
          child: Image.asset(
            BrandAssets.splashMark,
            width: 180,
            fit: BoxFit.contain,
            semanticLabel: 'AfroPay',
          ),
        ),
      ),
    );
  }
}

class AfroPayApp extends StatelessWidget {
  final LocaleController localeController;

  const AfroPayApp({super.key, required this.localeController});

  @override
  Widget build(BuildContext context) {
    return LocaleScope(
      controller: localeController,
      child: AnimatedBuilder(
        animation: localeController,
        builder: (context, _) {
          return MaterialApp.router(
            title: 'AfroPay',
            debugShowCheckedModeBanner: false,
            theme: AppTheme.light,
            locale: localeController.locale,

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
        },
      ),
    );
  }
}
