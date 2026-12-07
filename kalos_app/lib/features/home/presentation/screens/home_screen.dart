import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/widgets/kalos_header.dart';
import '../../../pay_bills/presentation/widgets/coming_soon_dialog.dart';
import '../../../../l10n/app_localizations.dart';
import '../widgets/action_button_large.dart';
import '../widgets/ad_carousel.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  Locale _locale = const Locale('fr');

  void _onLocaleChanged(Locale locale) {
    setState(() => _locale = locale);
    // NOTE : le changement de locale global de l'app sera branché
    // via un provider/state manager lors de l'intégration finale.
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return Scaffold(
      // Pas de bottomNavigationBar : navigation uniquement via les CTA.
      body: SafeArea(
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              KalosHeader(
                currentLocale: _locale,
                onLocaleChanged: _onLocaleChanged,
              ),
              const SizedBox(height: 8),
              const Padding(
                padding: EdgeInsets.symmetric(horizontal: 20),
                child: AdCarousel(),
              ),
              const SizedBox(height: 32),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: Column(
                  children: [
                    ActionButtonLarge(
                      icon: Icons.send_rounded,
                      title: l10n.sendMoney,
                      subtitle: l10n.sendMoneyDesc,
                      backgroundColor: AppColors.primary,
                      onTap: () => context.pushNamed('sendMoney'),
                    ),
                    const SizedBox(height: 16),
                    ActionButtonLarge(
                      icon: Icons.receipt_long_rounded,
                      title: l10n.payBills,
                      subtitle: l10n.payBillsDesc,
                      backgroundColor: AppColors.surface,
                      foregroundColor: AppColors.primary,
                      onTap: () => showComingSoonDialog(context),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}