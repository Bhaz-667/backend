// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for French (`fr`).
class AppLocalizationsFr extends AppLocalizations {
  AppLocalizationsFr([String locale = 'fr']) : super(locale);

  @override
  String get appName => 'AfroPay';

  @override
  String get sendMoney => 'Envoyer';

  @override
  String get sendMoneyDesc => 'Crypto vers Mobile Money';

  @override
  String get payBills => 'Payer une facture';

  @override
  String get payBillsDesc => 'Électricité, eau, télécoms...';

  @override
  String get comingSoonTitle => 'Bientôt disponible';

  @override
  String get comingSoonMessage =>
      'Le paiement de factures arrive très prochainement.';

  @override
  String get ok => 'OK';
}
