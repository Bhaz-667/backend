import 'package:flutter/foundation.dart';
import '../../data/models/send_money_data.dart';

/// Porte l'état du flux Send Money le temps des 3 étapes.
/// Un seul appel à notifyListeners() par mutation : les widgets qui
/// écoutent (via SendMoneyScope.of) se reconstruisent automatiquement.
class SendMoneyController extends ChangeNotifier {
  SendMoneyData _data = const SendMoneyData();
  SendMoneyData get data => _data;

  void setAmount(int amount) {
    _data = _data.copyWith(amount: amount);
    notifyListeners();
  }

  void setRecipientPhone(String phone) {
    _data = _data.copyWith(recipientPhone: phone);
    notifyListeners();
  }

  void setNetwork(UsdtNetwork network) {
    _data = _data.copyWith(network: network);
    notifyListeners();
  }

  void refreshExchangeRate() {
    // Simulation : le taux réel viendra de l'API (Tatum/Bitquery) côté backend.
    _data = _data.copyWith(exchangeRate: 610);
    notifyListeners();
  }
}