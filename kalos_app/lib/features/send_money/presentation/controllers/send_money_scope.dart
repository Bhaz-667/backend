import 'package:flutter/widgets.dart';
import 'send_money_controller.dart';

class SendMoneyScope extends InheritedNotifier<SendMoneyController> {
  const SendMoneyScope({
    super.key,
    required SendMoneyController controller,
    required super.child,
  }) : super(notifier: controller);

  /// Écoute les changements : à utiliser dans build().
  static SendMoneyController of(BuildContext context) {
    final scope = context.dependOnInheritedWidgetOfExactType<SendMoneyScope>();
    assert(scope != null, 'SendMoneyScope introuvable dans le contexte.');
    return scope!.notifier!;
  }

  /// Lecture ponctuelle sans écoute : à utiliser dans initState().
  static SendMoneyController read(BuildContext context) {
    final element = context
        .getElementForInheritedWidgetOfExactType<SendMoneyScope>();
    assert(element != null, 'SendMoneyScope introuvable dans le contexte.');
    return (element!.widget as SendMoneyScope).notifier!;
  }
}