import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:kalos_app/features/send_money/presentation/controllers/send_money_scope.dart';
import 'package:kalos_app/features/send_money/data/models/send_money_data.dart';
import '../widgets/send_money_step_scaffold.dart';
import '../widgets/network_option_tile.dart';
import '../widgets/exchange_rate_card.dart';

class SendMoneyNetworkScreen extends StatefulWidget {
  const SendMoneyNetworkScreen({super.key});

  @override
  State<SendMoneyNetworkScreen> createState() => _SendMoneyNetworkScreenState();
}

class _SendMoneyNetworkScreenState extends State<SendMoneyNetworkScreen> {
  UsdtNetwork? _selectedNetwork;
  late double _rate;

  @override
  void initState() {
    super.initState();
    final data = SendMoneyScope.read(context).data;
    _selectedNetwork = data.network;
    _rate = data.exchangeRate;
  }

  void _onContinue() {
    final controller = SendMoneyScope.read(context);
    if (_selectedNetwork != null) {
      controller.setNetwork(_selectedNetwork!);
      context.pushNamed('sendMoneyConfirm');
    }
  }

  void _onRefreshRate() {
    final controller = SendMoneyScope.read(context);
    controller.refreshExchangeRate();
    setState(() => _rate = controller.data.exchangeRate);
  }

  @override
  Widget build(BuildContext context) {
    return SendMoneyStepScaffold(
      stepIndex: 2,
      stepSubtitle: 'Choisissez le réseau',
      primaryButtonLabel: 'Continuer',
      onPrimaryPressed: _selectedNetwork != null ? _onContinue : null,
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          NetworkOptionTile(
            network: UsdtNetwork.trc20,
            isSelected: _selectedNetwork == UsdtNetwork.trc20,
            onTap: () => setState(() => _selectedNetwork = UsdtNetwork.trc20),
          ),
          const SizedBox(height: 12),
          NetworkOptionTile(
            network: UsdtNetwork.bep20,
            isSelected: _selectedNetwork == UsdtNetwork.bep20,
            onTap: () => setState(() => _selectedNetwork = UsdtNetwork.bep20),
          ),
          ExchangeRateCard(rate: _rate, onRefresh: _onRefreshRate),
        ],
      ),
    );
  }
}