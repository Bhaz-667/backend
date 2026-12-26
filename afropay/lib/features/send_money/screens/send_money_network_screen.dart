import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import 'package:kalos_app/features/send_money/presentation/controllers/send_money_scope.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/localization/app_strings.dart';
import '../../../../core/widgets/app_card.dart';
import '../../../../core/widgets/technical_error_text.dart';
import '../widgets/send_money_step_scaffold.dart';
import '../widgets/network_option_tile.dart';
import '../widgets/exchange_rate_card.dart';

class SendMoneyNetworkScreen extends StatelessWidget {
  const SendMoneyNetworkScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final controller = SendMoneyScope.of(context);
    final s = context.s;

    Widget networksContent;
    if (controller.loadingNetworks && controller.networks.isEmpty) {
      networksContent = AppCard(
        child: Row(
          children: [
            const SizedBox(
              width: 18,
              height: 18,
              child: CircularProgressIndicator(strokeWidth: 2),
            ),
            const SizedBox(width: 12),
            Text(
              s.t('send.networkLoading'),
              style: const TextStyle(
                color: AppColors.textSecondary,
                fontSize: 13,
              ),
            ),
          ],
        ),
      );
    } else if (controller.networksError != null &&
        controller.networks.isEmpty) {
      networksContent = AppCard(
        borderColor: Colors.red.shade200,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              s.t('send.networkError'),
              style: const TextStyle(
                color: Colors.red,
                fontWeight: FontWeight.w700,
                fontSize: 13,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              controller.networksError!.friendlyMessage(s),
              style: const TextStyle(
                color: AppColors.textSecondary,
                fontSize: 12,
              ),
            ),
            TechnicalErrorText(
              controller.networksError!.technicalDiagnostic,
            ),
            const SizedBox(height: 8),
            TextButton(
              onPressed: controller.loadNetworks,
              child: Text(s.t('common.retry')),
            ),
          ],
        ),
      );
    } else if (controller.networks.isEmpty) {
      networksContent = AppCard(
        child: Text(
          s.t('send.noNetworks'),
          style: const TextStyle(
            color: AppColors.textSecondary,
            fontSize: 13,
          ),
        ),
      );
    } else {
      networksContent = Column(
        children: [
          for (var i = 0; i < controller.networks.length; i++) ...[
            NetworkOptionTile(
              network: controller.networks[i],
              isSelected: controller.selectedNetwork?.networkCode ==
                  controller.networks[i].networkCode,
              onTap: () => controller.selectNetwork(controller.networks[i]),
            ),
            if (i != controller.networks.length - 1)
              const SizedBox(height: 12),
          ],
        ],
      );
    }

    return SendMoneyStepScaffold(
      stepIndex: 2,
      stepSubtitle: s.t('send.step2Subtitle'),
      primaryButtonLabel: s.t('send.continue'),
      onPrimaryPressed: controller.selectedNetwork != null
          ? () => context.pushNamed('sendMoneyConfirm')
          : null,
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          networksContent,
          if (controller.selectedNetwork == null &&
              controller.networks.isNotEmpty) ...[
            const SizedBox(height: 12),
            Text(
              s.t('send.selectNetwork'),
              style: const TextStyle(
                color: AppColors.textSecondary,
                fontSize: 12,
              ),
            ),
          ],
          ExchangeRateCard(
            rate: controller.exchangeRate,
            loading: controller.loadingRate,
            error: controller.rateError?.friendlyMessage(s),
            diagnostic: controller.rateError?.technicalDiagnostic,
            onRefresh: controller.refreshRate,
          ),
        ],
      ),
    );
  }
}
