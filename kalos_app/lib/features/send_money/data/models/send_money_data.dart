enum UsdtNetwork { trc20, bep20 }

class SendMoneyData {
  final int amount; // en FCFA
  final String recipientDialCode;
  final String recipientPhone;
  final UsdtNetwork? network;
  final double exchangeRate; // FCFA pour 1 USDT

  const SendMoneyData({
    this.amount = 25000,
    this.recipientDialCode = '+228',
    this.recipientPhone = '',
    this.network,
    this.exchangeRate = 610,
  });

  double get estimatedUsdt => amount / exchangeRate;

  bool get isAmountValid => amount >= 100 && amount <= 200000;
  bool get isPhoneValid => recipientPhone.trim().length >= 8;

  String get networkLabel {
    switch (network) {
      case UsdtNetwork.trc20:
        return 'USDT-TRC20';
      case UsdtNetwork.bep20:
        return 'USDT-BEP20';
      case null:
        return '';
    }
  }

  /// Adresse de dépôt simulée : sera fournie dynamiquement par le backend
  /// (Tatum/Bitquery) lors de l'intégration blockchain.
  String get mockDepositAddress {
    return network == UsdtNetwork.bep20
        ? '0x8fA3b1c9E2d47aC6b1F0E9d2A7C4b8E1F6a9D3c2'
        : 'TVf7x3TSx9A8rKJ1FJK6xQz8Y7qB3uJ7Qy';
  }

  SendMoneyData copyWith({
    int? amount,
    String? recipientDialCode,
    String? recipientPhone,
    UsdtNetwork? network,
    double? exchangeRate,
  }) {
    return SendMoneyData(
      amount: amount ?? this.amount,
      recipientDialCode: recipientDialCode ?? this.recipientDialCode,
      recipientPhone: recipientPhone ?? this.recipientPhone,
      network: network ?? this.network,
      exchangeRate: exchangeRate ?? this.exchangeRate,
    );
  }
}