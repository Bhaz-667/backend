import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/intl.dart';

import 'package:kalos_app/core/localization/app_strings.dart';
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
    final controller = SendMoneyScope.read(context);
    _amount = controller.amountFcfa;
    _phone = controller.recipientPhoneInput;
    _amountController = TextEditingController(
      text: _amount <= 0
          ? ''
          : NumberFormat.decimalPattern('fr').format(_amount),
    );
    _phoneController = TextEditingController(text: _phone);
  }

  @override
  void dispose() {
    _amountController.dispose();
    _phoneController.dispose();
    super.dispose();
  }

  void _onContinue() {
    final controller = SendMoneyScope.read(context);
    controller.setAmount(_amount);
    controller.setRecipientPhone(_phone);
    context.pushNamed('sendMoneyNetwork');
  }

  @override
  Widget build(BuildContext context) {
    final controller = SendMoneyScope.of(context);
    final s = context.s;
    final isValid = controller.isAmountValid && controller.isPhoneValid;

    return SendMoneyStepScaffold(
      stepIndex: 1,
      stepSubtitle: s.t('send.step1Subtitle'),
      primaryButtonLabel: s.t('send.continue'),
      onPrimaryPressed: isValid ? _onContinue : null,
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          AmountInputField(
            controller: _amountController,
            onChanged: (value) {
              setState(() => _amount = value);
              controller.setAmount(value);
            },
          ),
          const SizedBox(height: 24),
          RecipientPhoneField(
            controller: _phoneController,
            onChanged: (value) {
              setState(() => _phone = value);
              controller.setRecipientPhone(value);
            },
          ),
          if (!isValid && (_amount > 0 || _phone.trim().isNotEmpty)) ...[
            const SizedBox(height: 16),
            Text(
              s.t('send.invalidForm'),
              style: const TextStyle(
                color: Color(0xFFB45309),
                fontSize: 12,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ],
      ),
    );
  }
}
