import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../../../core/constants/app_colors.dart';
import '../../../../core/constants/brand_assets.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/widgets/app_drawer.dart';
import '../../../pay_bills/presentation/widgets/coming_soon_dialog.dart';
import '../widgets/action_button_large.dart';
import '../widgets/ad_carousel.dart';

class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final s = context.s;

    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.background,
        surfaceTintColor: Colors.transparent,
        leading: Builder(
          builder: (context) => IconButton(
            icon: const Icon(Icons.menu_rounded, color: AppColors.primary),
            tooltip: s.t('drawer.navigation'),
            onPressed: () => Scaffold.of(context).openDrawer(),
          ),
        ),
        titleSpacing: 0,
        title: Image.asset(
          BrandAssets.lockup,
          height: 30,
          fit: BoxFit.contain,
          semanticLabel: 'AfroPay',
        ),
      ),
      drawer: const AppDrawer(),
      body: SafeArea(
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const SizedBox(height: 8),
              const Padding(
                padding: EdgeInsets.symmetric(horizontal: 20),
                child: AdCarousel(),
              ),
              const SizedBox(height: 28),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: Column(
                  children: [
                    ActionButtonLarge(
                      icon: Icons.send_rounded,
                      title: s.t('home.sendTitle'),
                      subtitle: s.t('home.sendSubtitle'),
                      backgroundColor: AppColors.primary,
                      onTap: () => context.pushNamed('sendMoney'),
                    ),
                    const SizedBox(height: 16),
                    ActionButtonLarge(
                      icon: Icons.currency_exchange_rounded,
                      title: s.t('home.receiveTitle'),
                      subtitle: s.t('home.receiveSubtitle'),
                      backgroundColor: AppColors.accent,
                      onTap: () => context.pushNamed('mobileMoneyToCrypto'),
                    ),
                    const SizedBox(height: 16),
                    ActionButtonLarge(
                      icon: Icons.search_rounded,
                      title: s.t('home.trackTitle'),
                      subtitle: s.t('home.trackSubtitle'),
                      backgroundColor: AppColors.surface,
                      foregroundColor: AppColors.primary,
                      onTap: () => context.pushNamed('trackSearch'),
                    ),
                    const SizedBox(height: 16),
                    ActionButtonLarge(
                      icon: Icons.receipt_long_rounded,
                      title: s.t('home.payBillsTitle'),
                      subtitle: s.t('home.payBillsSubtitle'),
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
