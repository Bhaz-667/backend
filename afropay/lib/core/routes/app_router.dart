import 'package:go_router/go_router.dart';
import 'package:kalos_app/core/models/tracking_models.dart';
import 'package:kalos_app/features/home/presentation/screens/home_screen.dart';
import 'package:kalos_app/features/info/presentation/screens/about_screen.dart';
import 'package:kalos_app/features/info/presentation/screens/faq_screen.dart';
import 'package:kalos_app/features/info/presentation/screens/support_screen.dart';
import 'package:kalos_app/features/info/presentation/screens/terms_security_screen.dart';
import 'package:kalos_app/features/mobile_money_to_crypto/presentation/screens/mobile_money_to_crypto_screen.dart';
import 'package:kalos_app/features/send_money/screens/send_money_amount_screen.dart';
import 'package:kalos_app/features/send_money/screens/send_money_confirm_screen.dart';
import 'package:kalos_app/features/send_money/screens/send_money_flow_shell.dart';
import 'package:kalos_app/features/send_money/screens/send_money_network_screen.dart';
import 'package:kalos_app/features/tracking/presentation/screens/track_live_screen.dart';
import 'package:kalos_app/features/tracking/presentation/screens/track_search_screen.dart';

class AppRouter {
  AppRouter._();

  static final GoRouter router = GoRouter(
    initialLocation: '/',
    routes: [
      GoRoute(
        path: '/',
        name: 'home',
        builder: (context, state) => const HomeScreen(),
      ),

      // --- Flux 1 : Crypto -> Mobile Money ---
      GoRoute(
        path: '/send-money',
        name: 'sendMoney',
        redirect: (context, state) => '/send-money/amount',
      ),

      // ShellRoute : crée un unique SendMoneyController partagé
      // par les 3 étapes, tant qu'on reste dans ce sous-arbre de routes.
      ShellRoute(
        builder: (context, state, child) => SendMoneyFlowShell(child: child),
        routes: [
          GoRoute(
            path: '/send-money/amount',
            name: 'sendMoneyAmount',
            builder: (context, state) => const SendMoneyAmountScreen(),
          ),
          GoRoute(
            path: '/send-money/network',
            name: 'sendMoneyNetwork',
            builder: (context, state) => const SendMoneyNetworkScreen(),
          ),
          GoRoute(
            path: '/send-money/confirm',
            name: 'sendMoneyConfirm',
            builder: (context, state) => const SendMoneyConfirmScreen(),
          ),
        ],
      ),

      // --- Flux 2 : Mobile Money -> Crypto ---
      GoRoute(
        path: '/mobile-money-to-crypto',
        name: 'mobileMoneyToCrypto',
        builder: (context, state) => const MobileMoneyToCryptoScreen(),
      ),

      // --- Suivi de transaction ---
      GoRoute(
        path: '/track',
        name: 'trackSearch',
        builder: (context, state) => const TrackSearchScreen(),
      ),
      GoRoute(
        path: '/track/:reference',
        name: 'trackLive',
        builder: (context, state) {
          final reference = state.pathParameters['reference'] ?? '';
          final extra = state.extra;
          return TrackLiveScreen(
            reference: reference,
            flow: state.uri.queryParameters['flow'],
            initialSnapshot: extra is TrackingSnapshot ? extra : null,
          );
        },
      ),

      // --- Pages d'information (Drawer) ---
      GoRoute(
        path: '/faq',
        name: 'faq',
        builder: (context, state) => const FaqScreen(),
      ),
      GoRoute(
        path: '/about',
        name: 'about',
        builder: (context, state) => const AboutScreen(),
      ),
      GoRoute(
        path: '/support',
        name: 'support',
        builder: (context, state) => const SupportScreen(),
      ),
      GoRoute(
        path: '/terms',
        name: 'terms',
        builder: (context, state) => const TermsSecurityScreen(),
      ),
    ],
  );
}
