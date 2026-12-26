import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:package_info_plus/package_info_plus.dart';

import '../constants/app_colors.dart';
import '../constants/brand_assets.dart';
import '../localization/app_strings.dart';

class AppDrawer extends StatefulWidget {
  const AppDrawer({super.key});

  @override
  State<AppDrawer> createState() => _AppDrawerState();
}

class _AppDrawerState extends State<AppDrawer> {
  static const String _fallbackVersion = '1.0.0';

  String _version = _fallbackVersion;

  @override
  void initState() {
    super.initState();
    _loadVersion();
  }

  Future<void> _loadVersion() async {
    try {
      final info = await PackageInfo.fromPlatform();
      if (!mounted) return;
      final version = info.version.trim();
      if (version.isNotEmpty) {
        setState(() => _version = version);
      }
    } catch (_) {
      // Fallback sur la version du pubspec.yaml.
    }
  }

  void _go(BuildContext context, String routeName) {
    final router = GoRouter.of(context);
    Navigator.of(context).pop();
    router.pushNamed(routeName);
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final language = context.language;

    return Drawer(
      backgroundColor: AppColors.surface,
      child: SafeArea(
        child: Column(
          children: [
            Container(
              width: double.infinity,
              padding: const EdgeInsets.fromLTRB(20, 20, 20, 16),
              color: AppColors.primary,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Image.asset(
                    BrandAssets.markCircleDark,
                    width: 52,
                    height: 52,
                    fit: BoxFit.contain,
                    semanticLabel: 'AfroPay',
                  ),
                  const SizedBox(height: 10),
                  Text(
                    s.t('home.sendSubtitle'),
                    style: const TextStyle(
                      color: Colors.white70,
                      fontSize: 12,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ],
              ),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 16, 16, 8),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    s.t('drawer.language'),
                    style: const TextStyle(
                      color: AppColors.textSecondary,
                      fontSize: 12,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 8),
                  _LanguageSelector(
                    current: language,
                    onChanged: (lang) {
                      LocaleScope.read(context).setLanguage(lang);
                    },
                  ),
                ],
              ),
            ),
            const Divider(height: 1, color: AppColors.border),
            Expanded(
              child: ListView(
                padding: const EdgeInsets.symmetric(vertical: 8),
                children: [
                  Padding(
                    padding: const EdgeInsets.fromLTRB(20, 8, 20, 4),
                    child: Text(
                      s.t('drawer.navigation'),
                      style: const TextStyle(
                        color: AppColors.textSecondary,
                        fontSize: 12,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                  _DrawerItem(
                    icon: Icons.send_rounded,
                    label: s.t('drawer.c2m'),
                    onTap: () => _go(context, 'sendMoney'),
                  ),
                  _DrawerItem(
                    icon: Icons.currency_exchange_rounded,
                    label: s.t('drawer.mmToCrypto'),
                    onTap: () => _go(context, 'mobileMoneyToCrypto'),
                  ),
                  _DrawerItem(
                    icon: Icons.search_rounded,
                    label: s.t('drawer.track'),
                    onTap: () => _go(context, 'trackSearch'),
                  ),
                  const Divider(height: 20, color: AppColors.border),
                  _DrawerItem(
                    icon: Icons.help_outline_rounded,
                    label: s.t('drawer.faq'),
                    onTap: () => _go(context, 'faq'),
                  ),
                  _DrawerItem(
                    icon: Icons.info_outline_rounded,
                    label: s.t('drawer.about'),
                    onTap: () => _go(context, 'about'),
                  ),
                  _DrawerItem(
                    icon: Icons.support_agent_rounded,
                    label: s.t('drawer.support'),
                    onTap: () => _go(context, 'support'),
                  ),
                  _DrawerItem(
                    icon: Icons.shield_outlined,
                    label: s.t('drawer.terms'),
                    onTap: () => _go(context, 'terms'),
                  ),
                ],
              ),
            ),
            const Divider(height: 1, color: AppColors.border),
            Padding(
              padding: const EdgeInsets.fromLTRB(20, 12, 20, 14),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Icon(
                    Icons.verified_outlined,
                    size: 16,
                    color: AppColors.textSecondary,
                  ),
                  const SizedBox(width: 6),
                  Text(
                    s.t('drawer.version', {'version': _version}),
                    style: const TextStyle(
                      color: AppColors.textSecondary,
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _DrawerItem extends StatelessWidget {
  final IconData icon;
  final String label;
  final VoidCallback onTap;

  const _DrawerItem({
    required this.icon,
    required this.label,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return ListTile(
      leading: Icon(icon, color: AppColors.primary, size: 22),
      title: Text(
        label,
        style: const TextStyle(
          color: AppColors.textPrimary,
          fontSize: 14,
          fontWeight: FontWeight.w600,
        ),
      ),
      onTap: onTap,
      dense: true,
      visualDensity: VisualDensity.compact,
    );
  }
}

class _LanguageSelector extends StatelessWidget {
  final AppLanguage current;
  final ValueChanged<AppLanguage> onChanged;

  const _LanguageSelector({
    required this.current,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: AppColors.background,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppColors.border),
      ),
      child: Row(
        children: [
          Expanded(child: _button('FR', AppLanguage.fr)),
          const SizedBox(width: 4),
          Expanded(child: _button('EN', AppLanguage.en)),
        ],
      ),
    );
  }

  Widget _button(String label, AppLanguage language) {
    final selected = current == language;
    return GestureDetector(
      onTap: () => onChanged(language),
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10),
        decoration: BoxDecoration(
          color: selected ? AppColors.primary : Colors.transparent,
          borderRadius: BorderRadius.circular(9),
        ),
        alignment: Alignment.center,
        child: Text(
          label,
          style: TextStyle(
            color: selected ? Colors.white : AppColors.textPrimary,
            fontWeight: FontWeight.w700,
            fontSize: 13,
          ),
        ),
      ),
    );
  }
}
