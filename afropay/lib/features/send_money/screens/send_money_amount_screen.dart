import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/intl.dart';
import 'package:kalos_app/features/send_money/presentation/controllers/send_money_scope.dart';
import '../widgets/send_money_step_scaffold.dart';
import '../widgets/amount_input_field.dart';
import '../widgets/recipient_phone_field.dart';

class SendMoneyAmountScreen extends StatefulWidget {
  const SendMoneyAmountScreen({super.key});

  @override
  State<SendMoneyAmountScreen> createState() => _SendMoneyAmountScreenState();
}

class _SendMoneyAmountScreenState extends State<SendMoneyAmountScreen> {
  late final TextEditingController _amountController;
  late final TextEditingController _phoneController;
  late int _amount;
  late String _phone;

  @override
  void initState() {
    super.initState();
    final data = SendMoneyScope.read(context).data;
    _amount = data.amount;
    _phone = data.recipientPhone;
    _amountController = TextEditingController(
      text: _amount == 0 ? '' : NumberFormat.decimalPattern('fr').format(_amount),
    );
    _phoneController = TextEditingController(text: _phone);
  }

  @override
  void dispose() {
    _amountController.dispose();
    _phoneController.dispose();
    super.dispose();
  }

  bool get _isValid =>
      _amount >= 100 && _amount <= 200000 && _phone.trim().length >= 8;

  void _onContinue() {
    final controller = SendMoneyScope.read(context);
    controller.setAmount(_amount);
    controller.setRecipientPhone(_phone);
    context.pushNamed('sendMoneyNetwork');
  }

  @override
  Widget build(BuildContext context) {
    return SendMoneyStepScaffold(
      stepIndex: 1,
      stepSubtitle: 'Saisissez les informations du transfert',
      primaryButtonLabel: 'Continuer',
      onPrimaryPressed: _isValid ? _onContinue : null,
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          AmountInputField(
            controller: _amountController,
            onChanged: (value) => setState(() => _amount = value),
          ),
          const SizedBox(height: 24),
          RecipientPhoneField(
            controller: _phoneController,
            onChanged: (value) => setState(() => _phone = value),
          ),
        ],
      ),
    );
  }
}