import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:kalos_app/features/send_money/presentation/controllers/send_money_scope.dart';
import '../widgets/send_money_step_scaffold.dart';
import '../widgets/transaction_summary_card.dart';
import '../widgets/deposit_address_card.dart';

class SendMoneyConfirmScreen extends StatelessWidget {
  const SendMoneyConfirmScreen({super.key});

  void _onValidate(BuildContext context) {
    showDialog(
      context: context,
      builder: (context) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        title: const Text('Transaction initiée'),
        content: const Text(
          "Ceci est une simulation d'interface : aucune transaction réelle "
              "n'a été envoyée. L'intégration blockchain sera branchée dans une "
              "prochaine phase.",
        ),
        actions: [
          TextButton(
            onPressed: () {
              Navigator.of(context).pop();
              context.go('/');
            },
            child: const Text("Retour à l'accueil"),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final data = SendMoneyScope.of(context).data;

    return SendMoneyStepScaffold(
      stepIndex: 3,
      stepSubtitle: 'Validez la transaction',
      primaryButtonLabel: 'Valider la transaction',
      onPrimaryPressed: () => _onValidate(context),
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          TransactionSummaryCard(data: data),
          DepositAddressCard(
            networkLabel: data.networkLabel,
            address: data.mockDepositAddress,
          ),
        ],
      ),
    );
  }
}