// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get appName => 'AfroPay';

  @override
  String get sendMoney => 'Send Money';

  @override
  String get sendMoneyDesc => 'Crypto to Mobile Money';

  @override
  String get payBills => 'Pay Bills';

  @override
  String get payBillsDesc => 'Electricity, water, telecom...';

  @override
  String get comingSoonTitle => 'Coming soon';

  @override
  String get comingSoonMessage => 'Bill payment is launching very soon.';

  @override
  String get ok => 'OK';
}
