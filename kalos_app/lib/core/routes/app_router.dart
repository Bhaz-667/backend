import 'package:go_router/go_router.dart';
import 'package:kalos_app/features/home/presentation/screens/home_screen.dart';
import 'package:kalos_app/features/send_money/screens/send_money_flow_shell.dart';
import 'package:kalos_app/features/send_money/screens/send_money_amount_screen.dart';
import 'package:kalos_app/features/send_money/screens/send_money_network_screen.dart';
import 'package:kalos_app/features/send_money/screens/send_money_confirm_screen.dart';
class AppRouter {
  AppRouter._();

  static final GoRouter router = GoRouter(
    initialLocation: '/',
    routes: [
      // --- AJOUTE CES LIGNES ---
      GoRoute(
        path: '/',
        name: 'home',
        builder: (context, state) => const HomeScreen(),
      ),
      // -------------------------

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

      // Pay Bills n'a volontairement pas de route :
      // c'est un pop-up déclenché depuis l'accueil (voir coming_soon_dialog.dart)
    ],
  );
}