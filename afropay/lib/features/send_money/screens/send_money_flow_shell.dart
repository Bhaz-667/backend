import 'package:flutter/material.dart';
import 'package:kalos_app/features/send_money/presentation/controllers/send_money_controller.dart';
import 'package:kalos_app/features/send_money/presentation/controllers/send_money_scope.dart';

class SendMoneyFlowShell extends StatefulWidget {
  final Widget child;
  const SendMoneyFlowShell({super.key, required this.child});

  @override
  State<SendMoneyFlowShell> createState() => _SendMoneyFlowShellState();
}

class _SendMoneyFlowShellState extends State<SendMoneyFlowShell> {
  late final SendMoneyController _controller;

  @override
  void initState() {
    super.initState();
    _controller = SendMoneyController();
    _controller.loadReferenceData();
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return SendMoneyScope(controller: _controller, child: widget.child);
  }
}
