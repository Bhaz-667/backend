import 'package:flutter/widgets.dart';
import 'package:shared_preferences/shared_preferences.dart';

enum AppLanguage {
  fr,
  en;

  String get code => name;
  Locale get locale => Locale(code);

  static AppLanguage fromCode(String? code) {
    return code == 'en' ? AppLanguage.en : AppLanguage.fr;
  }
}

/// Service de traduction léger FR/EN, sans dépendance externe.
class AppStrings {
  final AppLanguage language;

  const AppStrings(this.language);

  Map<String, String> get _map => language == AppLanguage.en ? _en : _fr;

  String t(String key, [Map<String, String>? params]) {
    var value = _map[key] ?? _fr[key] ?? key;
    if (params != null) {
      params.forEach((k, v) {
        value = value.replaceAll('{$k}', v);
      });
    }
    return value;
  }

  String? maybeT(String key) {
    return _map[key] ?? _fr[key];
  }

  String statusLabel(String? status) {
    if (status == null || status.isEmpty) return t('status.UNKNOWN');
    return maybeT('status.$status') ?? status;
  }
}

class LocaleController extends ChangeNotifier {
  static const _preferenceKey = 'kalos_language';

  AppLanguage _language = AppLanguage.fr;
  bool _loaded = false;

  AppLanguage get language => _language;
  Locale get locale => _language.locale;
  AppStrings get strings => AppStrings(_language);
  bool get loaded => _loaded;

  Future<void> load() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      _language = AppLanguage.fromCode(prefs.getString(_preferenceKey));
    } catch (_) {
      _language = AppLanguage.fr;
    }
    _loaded = true;
    notifyListeners();
  }

  Future<void> setLanguage(AppLanguage language) async {
    if (_language == language) return;
    _language = language;
    notifyListeners();
    try {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setString(_preferenceKey, language.code);
    } catch (_) {
      // La préférence reste appliquée en mémoire même si la persistance échoue.
    }
  }
}

class LocaleScope extends InheritedNotifier<LocaleController> {
  const LocaleScope({
    super.key,
    required LocaleController controller,
    required super.child,
  }) : super(notifier: controller);

  static LocaleController of(BuildContext context) {
    final scope = context.dependOnInheritedWidgetOfExactType<LocaleScope>();
    assert(scope != null, 'LocaleScope introuvable dans le contexte.');
    return scope!.notifier!;
  }

  static LocaleController read(BuildContext context) {
    final element =
        context.getElementForInheritedWidgetOfExactType<LocaleScope>();
    assert(element != null, 'LocaleScope introuvable dans le contexte.');
    return (element!.widget as LocaleScope).notifier!;
  }
}

extension LocaleContextX on BuildContext {
  AppStrings get s => LocaleScope.of(this).strings;
  AppLanguage get language => LocaleScope.of(this).language;
  AppStrings get sRead => LocaleScope.read(this).strings;
  AppLanguage get languageRead => LocaleScope.read(this).language;
}

const Map<String, String> _fr = {
  'app.name': 'AfroPay',
  'common.continue': 'Continuer',
  'common.retry': 'Réessayer',
  'common.copy': 'Copier',
  'common.copied': 'Copié',
  'common.refresh': 'Actualiser',
  'common.loading': 'Chargement...',
  'common.back': 'Retour',
  'common.ok': 'OK',
  'common.error': 'Erreur',
  'common.unavailable': '—',
  'common.close': 'Fermer',
  'language.fr': 'Français',
  'language.en': 'English',
  'drawer.language': 'Langue',
  'drawer.navigation': 'Navigation',
  'drawer.c2m': 'Crypto vers Mobile Money',
  'drawer.track': 'Suivre une transaction',
  'drawer.mmToCrypto': 'Mobile Money vers Crypto',
  'drawer.faq': 'FAQ',
  'drawer.about': 'À propos',
  'drawer.support': 'Aide & Support',
  'drawer.terms': 'Conditions / Sécurité',
  'drawer.version': 'Version {version}',
  'home.sendTitle': 'Envoyer',
  'home.sendSubtitle': 'Crypto vers Mobile Money',
  'home.receiveTitle': 'Mobile Money vers Crypto',
  'home.receiveSubtitle': 'Achetez des USDT avec Mobile Money',
  'home.trackTitle': 'Suivre une transaction',
  'home.trackSubtitle': 'Rechercher une opération par référence KAL-...',
  'home.payBillsTitle': 'Payer une facture',
  'home.payBillsSubtitle': 'Électricité, eau, télécoms...',
  'payBills.comingSoonTitle': 'Bientôt disponible',
  'payBills.comingSoonMessage':
      'Le paiement de factures arrive très prochainement.',
  'send.headerTitle': "Envoyer de l'argent",
  'send.stepOf': 'Étape {current} sur {total}',
  'send.step1Subtitle': 'Saisissez les informations du transfert',
  'send.step2Subtitle': 'Choisissez le réseau',
  'send.step3Subtitle': 'Validez la transaction',
  'send.amountLabel': 'Montant',
  'send.amountRange': 'De 100 à 200 000 FCFA',
  'send.phoneLabel': 'Numéro du destinataire',
  'send.phoneHint': '90 12 34 56 ou +228...',
  'send.phoneHelp': 'Vérifiez bien le numéro du destinataire.',
  'send.phoneNormalized': 'Format international : {phone}',
  'send.continue': 'Continuer',
  'send.networkLoading': 'Chargement des réseaux...',
  'send.networkError': 'Impossible de charger les réseaux.',
  'send.noNetworks': 'Aucun réseau disponible pour le moment.',
  'send.selectNetwork': 'Sélectionnez un réseau pour continuer.',
  'send.networkFee': 'Frais réseau estimés : {fee} USDT',
  'send.networkRange': 'De {min} à {max} FCFA',
  'send.rateTitle': 'Taux de change (indicatif)',
  'send.rateValue': '1 USDT = {rate} FCFA',
  'send.rateUpdated': 'Le taux est mis à jour en temps réel.',
  'send.rateLoading': 'Chargement du taux...',
  'send.quoteTitle': 'Estimation',
  'send.quoteLoading': 'Calcul de l’estimation...',
  'send.quoteRetry': 'Réessayer',
  'send.exchangeRateApplied': 'Taux appliqué',
  'send.amountUsdt': 'Montant en USDT',
  'send.estimatedNetworkFee': 'Frais réseau estimés',
  'send.commissionFcfa': 'Commission',
  'send.netPayoutFcfa': 'Montant net à recevoir',
  'send.commissionUsdt': 'Commission (USDT)',
  'send.summaryTitle': 'Récapitulatif',
  'send.recipientPhone': 'Téléphone bénéficiaire',
  'send.selectedNetwork': 'Réseau sélectionné',
  'send.amountToSend': 'Montant à envoyer',
  'send.initiate': 'Initier la transaction',
  'send.initiating': 'Initiation en cours...',
  'send.invalidForm': 'Veuillez vérifier le montant et le numéro de téléphone.',
  'm2c.title': 'Mobile Money vers Crypto',
  'm2c.subtitle': 'Achetez des USDT et recevez-les sur votre adresse crypto.',
  'm2c.payerPhoneLabel': 'Numéro Mobile Money payeur',
  'm2c.payerPhoneHelp':
      'L’opérateur est détecté automatiquement à partir du préfixe.',
  'm2c.receptionAddressLabel': 'Adresse de réception USDT',
  'm2c.receptionAddressHint': 'Adresse de votre portefeuille',
  'm2c.receptionAddressHelp':
      'L’adresse est vérifiée par le serveur avant l’initiation de l’opération.',
  'm2c.quoteTitle': 'Devis indicatif',
  'm2c.grossUsdt': 'Montant brut',
  'm2c.commissionUsdt': 'Commission',
  'm2c.commissionFcfa': 'Commission en FCFA',
  'm2c.networkFeeUsdt': 'Frais réseau',
  'm2c.netUsdt': 'Vous recevrez',
  'm2c.initiate': 'Initier l’achat',
  'm2c.initiating': 'Initiation en cours...',
  'm2c.missingFields':
      'Veuillez renseigner tous les champs obligatoires correctement.',
  'm2c.quoteHint':
      'Le devis s’affiche automatiquement après saisie du montant et du réseau.',
  'track.searchTitle': 'Suivre une transaction',
  'track.searchSubtitle':
      'Saisissez la référence unique KAL-XXXXXXXX reçue lors de l’initiation.',
  'track.referenceLabel': 'Référence de la transaction',
  'track.referenceHint': 'KAL-XXXXXXXX',
  'track.paste': 'Coller',
  'track.search': 'Rechercher',
  'track.searching': 'Recherche en cours...',
  'track.invalidReference':
      'Référence invalide. Format attendu : KAL-XXXXXXXX.',
  'track.notFound':
      'Aucune transaction trouvée pour cette référence. Vérifiez la référence et réessayez.',
  'track.clipboardEmpty': 'Le presse-papiers est vide.',
  'track.liveTitle': 'Suivi en direct',
  'track.loading': 'Chargement du suivi...',
  'track.loadError': 'Impossible de charger cette transaction.',
  'track.referenceCardTitle': 'Référence unique',
  'track.copyReference': 'Copier la référence',
  'track.referenceCopied': 'Référence copiée dans le presse-papiers.',
  'track.referenceAdvice':
      'Conservez précieusement cette référence ou faites une capture d’écran : elle est indispensable pour suivre votre opération ou contacter le support.',
  'track.status': 'Statut',
  'track.refresh': 'Actualiser',
  'track.refreshing': 'Actualisation...',
  'track.autoRefresh': 'Mise à jour automatique toutes les 5 secondes.',
  'track.terminalNote':
      'Statut final atteint : le suivi automatique est arrêté.',
  'track.detailsTitle': 'Détails de l’opération',
  'track.direction': 'Sens de l’opération',
  'track.directionC2M': 'Crypto → Mobile Money',
  'track.directionM2C': 'Mobile Money → Crypto',
  'track.amountFcfa': 'Montant en FCFA',
  'track.amountUsdt': 'Montant en USD / USDT',
  'track.network': 'Réseau crypto',
  'track.phone': 'Numéro de téléphone',
  'track.operator': 'Opérateur Mobile Money',
  'track.createdAt': 'Date de création',
  'track.expiresAt': 'Date d’expiration',
  'track.completedAt': 'Date de finalisation',
  'track.exchangeRate': 'Taux appliqué',
  'track.estimatedNetworkFee': 'Frais réseau estimés',
  'track.commission': 'Commission',
  'track.netPayout': 'Montant net à recevoir',
  'track.netUsdt': 'Net à recevoir (USDT)',
  'track.grossUsdt': 'Montant brut (USDT)',
  'track.depositTitle': 'Dépôt crypto à effectuer',
  'track.depositInstruction':
      'Envoyez exactement {amount} USDT sur l’adresse ci-dessous. La transaction sera détectée automatiquement après confirmation.',
  'track.depositAddress': 'Adresse de dépôt',
  'track.copyAddress': 'Copier l’adresse',
  'track.addressCopied': 'Adresse copiée dans le presse-papiers.',
  'track.exactAmount': 'Montant exact à envoyer',
  'track.requiredConfirmations': 'Confirmations requises',
  'track.currentConfirmations': 'Confirmations actuelles',
  'track.onChainTxHash': 'Hash de transaction',
  'track.payoutReference': 'Référence du payout / hash',
  'track.explorerUrl': 'Lien explorateur',
  'track.receptionAddress': 'Adresse de réception',
  'track.receptionAddressHint':
      'Vos USDT seront envoyés à cette adresse après confirmation du paiement.',
  'track.mmInstruction':
      'Validez le paiement Mobile Money sur votre téléphone. Le statut se mettra à jour automatiquement.',
  'track.failureReason': 'Motif de l’échec',
  'track.message': 'Message',
  'track.demoSection': 'Mode démonstration',
  'track.simulateSuccess': 'Simuler paiement réussi',
  'track.simulateFailure': 'Simuler échec',
  'track.simulationSent':
      'Simulation envoyée. Actualisation du statut en cours...',
  'track.simulationFailed': 'Simulation impossible : {message}',
  'track.pollError': 'Dernière mise à jour impossible : {message}',
  'track.referenceMissing': 'Référence manquante.',
  'status.UNKNOWN': 'Statut inconnu',
  'status.PENDING': 'En attente',
  'status.AWAITING_DEPOSIT': 'En attente de dépôt',
  'status.DEPOSIT_DETECTED': 'Dépôt détecté',
  'status.DEPOSIT_CONFIRMED': 'Dépôt confirmé',
  'status.PAYMENT_PROCESSING': 'Versement en cours',
  'status.AWAITING_MOBILE_MONEY_PAYMENT':
      'En attente de paiement Mobile Money',
  'status.MOBILE_MONEY_PAYMENT_DETECTED':
      'Paiement Mobile Money détecté',
  'status.MOBILE_MONEY_PAYMENT_CONFIRMED':
      'Paiement Mobile Money confirmé',
  'status.CRYPTO_PAYOUT_PROCESSING': 'Envoi crypto en cours',
  'status.COMPLETED': 'Terminée',
  'status.FAILED': 'Échouée',
  'status.EXPIRED': 'Expirée',
  'status.CANCELLED': 'Annulée',
  'status.REFUNDED': 'Remboursée',
  'error.network':
      'Impossible de joindre le serveur. Vérifiez votre connexion puis réessayez.',
  'error.timeout':
      'Le serveur met trop de temps à répondre. Veuillez réessayer.',
  'error.badRequest':
      'La requête est invalide. Vérifiez les informations saisies.',
  'error.blacklisted':
      'Opération refusée : ce numéro ou cette adresse est bloqué pour des raisons de sécurité.',
  'error.forbidden': 'Vous n’êtes pas autorisé à effectuer cette opération.',
  'error.notFound':
      'Ressource introuvable. La référence ou l’opération n’existe pas.',
  'error.idempotency':
      'Une requête identique est déjà en cours ou la clé d’idempotence a été réutilisée avec un contenu différent. Veuillez réessayer.',
  'error.rateLimit':
      'Trop de requêtes envoyées. Veuillez patienter quelques instants avant de réessayer.',
  'error.unavailable':
      'Service temporairement indisponible. Veuillez réessayer dans quelques instants.',
  'error.server': 'Le serveur a rencontré une erreur. Veuillez réessayer.',
  'error.unexpected':
      'Une erreur inattendue est survenue. Veuillez réessayer.',
  'error.invalidResponse': 'Réponse inattendue du serveur.',
  'error.invalidReceptionAddress':
      'Adresse de réception invalide pour ce réseau. Vérifiez-la puis réessayez.',
  'error.unsupportedPhone':
      'Ce numéro de téléphone n’est pas pris en charge par le service.',
  'error.amountRange':
      'Le montant doit être compris entre 100 et 200 000 FCFA.',
  'error.amountTooLow':
      'Le montant est trop faible pour couvrir la commission et les frais réseau.',
  'error.mockUnavailable':
      'Simulation indisponible : le backend n’est pas en profil mock-mm ou l’opération n’est pas encore prête.',
  'faq.title': 'FAQ',
  'faq.q1': 'Combien de temps prend la confirmation d’une transaction crypto ?',
  'faq.a1':
      'Le délai dépend du réseau et du nombre de confirmations requises. Une fois le dépôt détecté, le suivi se met à jour automatiquement toutes les 5 secondes jusqu’au statut final.',
  'faq.q2': 'Comment sont calculés les frais et le taux ?',
  'faq.a2':
      'Le devis affiche le taux appliqué, les frais réseau estimés, la commission et le montant net. Le taux est figé au moment de l’initiation de la transaction.',
  'faq.q3': 'Quels réseaux sont supportés ?',
  'faq.a3':
      'Les réseaux USDT-TRC20 et USDT-BEP20 sont proposés selon leur disponibilité.',
  'faq.q4': 'Que faire si ma transaction reste en attente ?',
  'faq.a4':
      'Vérifiez que le montant exact et l’adresse de dépôt ont été utilisés. Si le statut ne change pas, copiez la référence KAL-XXXXXXXX et contactez l’administrateur.',
  'faq.q5': 'Pourquoi conserver la référence unique KAL-... ?',
  'faq.a5':
      'La référence KAL-XXXXXXXX identifie votre opération de manière unique. Elle est indispensable pour suivre la transaction ou obtenir de l’aide auprès du support.',
  'about.title': 'À propos',
  'about.intro':
      'La plateforme facilite le transfert de valeur entre le Mobile Money et les cryptomonnaies, sans création de compte.',
  'about.flow1Title': 'Flux 1 : Crypto → Mobile Money',
  'about.flow1Text':
      'Vous envoyez des USDT sur l’adresse de dépôt générée, puis le montant est versé en FCFA sur le numéro Mobile Money du bénéficiaire.',
  'about.flow2Title': 'Flux 2 : Mobile Money → Crypto',
  'about.flow2Text':
      'Vous payez en FCFA depuis votre compte Mobile Money et recevez les USDT nets sur l’adresse crypto de votre choix.',
  'support.title': 'Aide & Support',
  'support.instructions':
      'Pour toute difficulté, conservez votre référence unique KAL-XXXXXXXX et communiquez-la à notre équipe support. Elle permet de retrouver et suivre votre opération.',
  'support.trackButton': 'Suivre une transaction',
  'support.contactTitle': 'Contact',
  'support.contactNote':
      'Pour toute question sur une opération en cours, indiquez la référence de la transaction.',
  'terms.title': 'Conditions / Sécurité',
  'terms.noAccountTitle': 'Fonctionnement sans création de compte',
  'terms.noAccountText':
      'Aucun compte ni mot de passe n’est nécessaire : chaque opération est identifiée par sa référence unique et suivie en direct.',
  'terms.addressTitle': 'Vérification d’adresse',
  'terms.addressText':
      'L’adresse de réception est vérifiée côté serveur avant l’envoi des fonds. Relisez-la attentivement : une adresse erronée peut entraîner une perte définitive.',
  'terms.idempotencyTitle': 'Idempotence des initiations',
  'terms.idempotencyText':
      'Chaque initiation utilise une clé d’idempotence unique réutilisée lors d’une nouvelle tentative du même payload, évitant ainsi les doubles débits.',
  'terms.traceabilityTitle': 'Traçabilité',
  'terms.traceabilityText':
      'Chaque étape de l’opération est enregistrée et consultable par référence. Conservez votre référence KAL-XXXXXXXX pour tout suivi ou demande d’assistance.',
};

const Map<String, String> _en = {
  'app.name': 'AfroPay',
  'common.continue': 'Continue',
  'common.retry': 'Retry',
  'common.copy': 'Copy',
  'common.copied': 'Copied',
  'common.refresh': 'Refresh',
  'common.loading': 'Loading...',
  'common.back': 'Back',
  'common.ok': 'OK',
  'common.error': 'Error',
  'common.unavailable': '—',
  'common.close': 'Close',
  'language.fr': 'Français',
  'language.en': 'English',
  'drawer.language': 'Language',
  'drawer.navigation': 'Navigation',
  'drawer.c2m': 'Crypto to Mobile Money',
  'drawer.track': 'Track a transaction',
  'drawer.mmToCrypto': 'Mobile Money to Crypto',
  'drawer.faq': 'FAQ',
  'drawer.about': 'About',
  'drawer.support': 'Help & Support',
  'drawer.terms': 'Terms / Security',
  'drawer.version': 'Version {version}',
  'home.sendTitle': 'Send Money',
  'home.sendSubtitle': 'Crypto to Mobile Money',
  'home.receiveTitle': 'Mobile Money to Crypto',
  'home.receiveSubtitle': 'Buy USDT with Mobile Money',
  'home.trackTitle': 'Track a transaction',
  'home.trackSubtitle': 'Find an operation by its KAL-... reference',
  'home.payBillsTitle': 'Pay Bills',
  'home.payBillsSubtitle': 'Electricity, water, telecom...',
  'payBills.comingSoonTitle': 'Coming soon',
  'payBills.comingSoonMessage': 'Bill payment is launching very soon.',
  'send.headerTitle': 'Send Money',
  'send.stepOf': 'Step {current} of {total}',
  'send.step1Subtitle': 'Enter transfer details',
  'send.step2Subtitle': 'Choose the network',
  'send.step3Subtitle': 'Review the transaction',
  'send.amountLabel': 'Amount',
  'send.amountRange': 'From 100 to 200,000 XOF',
  'send.phoneLabel': 'Recipient phone number',
  'send.phoneHint': '90 12 34 56 or +228...',
  'send.phoneHelp': 'Please check the recipient number carefully.',
  'send.phoneNormalized': 'International format: {phone}',
  'send.continue': 'Continue',
  'send.networkLoading': 'Loading networks...',
  'send.networkError': 'Unable to load networks.',
  'send.noNetworks': 'No network available at the moment.',
  'send.selectNetwork': 'Select a network to continue.',
  'send.networkFee': 'Estimated network fee: {fee} USDT',
  'send.networkRange': 'From {min} to {max} XOF',
  'send.rateTitle': 'Exchange rate (indicative)',
  'send.rateValue': '1 USDT = {rate} XOF',
  'send.rateUpdated': 'The rate is updated in real time.',
  'send.rateLoading': 'Loading rate...',
  'send.quoteTitle': 'Quote',
  'send.quoteLoading': 'Calculating quote...',
  'send.quoteRetry': 'Retry',
  'send.exchangeRateApplied': 'Applied rate',
  'send.amountUsdt': 'Amount in USDT',
  'send.estimatedNetworkFee': 'Estimated network fee',
  'send.commissionFcfa': 'Fee',
  'send.netPayoutFcfa': 'Net payout',
  'send.commissionUsdt': 'Fee (USDT)',
  'send.summaryTitle': 'Summary',
  'send.recipientPhone': 'Recipient phone',
  'send.selectedNetwork': 'Selected network',
  'send.amountToSend': 'Amount to send',
  'send.initiate': 'Initiate transaction',
  'send.initiating': 'Initiating...',
  'send.invalidForm': 'Please check the amount and phone number.',
  'm2c.title': 'Mobile Money to Crypto',
  'm2c.subtitle': 'Buy USDT and receive them at your crypto address.',
  'm2c.payerPhoneLabel': 'Payer Mobile Money number',
  'm2c.payerPhoneHelp':
      'The operator is detected automatically from the phone prefix.',
  'm2c.receptionAddressLabel': 'USDT receiving address',
  'm2c.receptionAddressHint': 'Your wallet address',
  'm2c.receptionAddressHelp':
      'The address is validated by the server before the operation is initiated.',
  'm2c.quoteTitle': 'Indicative quote',
  'm2c.grossUsdt': 'Gross amount',
  'm2c.commissionUsdt': 'Fee',
  'm2c.commissionFcfa': 'Fee in XOF',
  'm2c.networkFeeUsdt': 'Network fee',
  'm2c.netUsdt': 'You will receive',
  'm2c.initiate': 'Initiate purchase',
  'm2c.initiating': 'Initiating...',
  'm2c.missingFields': 'Please fill in all required fields correctly.',
  'm2c.quoteHint':
      'The quote appears automatically once amount and network are entered.',
  'track.searchTitle': 'Track a transaction',
  'track.searchSubtitle':
      'Enter the unique KAL-XXXXXXXX reference received at initiation.',
  'track.referenceLabel': 'Transaction reference',
  'track.referenceHint': 'KAL-XXXXXXXX',
  'track.paste': 'Paste',
  'track.search': 'Search',
  'track.searching': 'Searching...',
  'track.invalidReference':
      'Invalid reference. Expected format: KAL-XXXXXXXX.',
  'track.notFound':
      'No transaction found for this reference. Check the reference and try again.',
  'track.clipboardEmpty': 'The clipboard is empty.',
  'track.liveTitle': 'Live tracking',
  'track.loading': 'Loading tracking...',
  'track.loadError': 'Unable to load this transaction.',
  'track.referenceCardTitle': 'Unique reference',
  'track.copyReference': 'Copy reference',
  'track.referenceCopied': 'Reference copied to clipboard.',
  'track.referenceAdvice':
      'Keep this reference safe or take a screenshot: it is essential to track your operation or contact support.',
  'track.status': 'Status',
  'track.refresh': 'Refresh',
  'track.refreshing': 'Refreshing...',
  'track.autoRefresh': 'Automatic refresh every 5 seconds.',
  'track.terminalNote': 'Final status reached: automatic tracking stopped.',
  'track.detailsTitle': 'Operation details',
  'track.direction': 'Operation direction',
  'track.directionC2M': 'Crypto → Mobile Money',
  'track.directionM2C': 'Mobile Money → Crypto',
  'track.amountFcfa': 'Amount in XOF',
  'track.amountUsdt': 'Amount in USD / USDT',
  'track.network': 'Crypto network',
  'track.phone': 'Phone number',
  'track.operator': 'Mobile Money operator',
  'track.createdAt': 'Creation date',
  'track.expiresAt': 'Expiration date',
  'track.completedAt': 'Completion date',
  'track.exchangeRate': 'Applied rate',
  'track.estimatedNetworkFee': 'Estimated network fee',
  'track.commission': 'Fee',
  'track.netPayout': 'Net payout',
  'track.netUsdt': 'Net to receive (USDT)',
  'track.grossUsdt': 'Gross amount (USDT)',
  'track.depositTitle': 'Crypto deposit to make',
  'track.depositInstruction':
      'Send exactly {amount} USDT to the address below. The transaction will be detected automatically after confirmation.',
  'track.depositAddress': 'Deposit address',
  'track.copyAddress': 'Copy address',
  'track.addressCopied': 'Address copied to clipboard.',
  'track.exactAmount': 'Exact amount to send',
  'track.requiredConfirmations': 'Required confirmations',
  'track.currentConfirmations': 'Current confirmations',
  'track.onChainTxHash': 'Transaction hash',
  'track.payoutReference': 'Payout reference / hash',
  'track.explorerUrl': 'Explorer link',
  'track.receptionAddress': 'Receiving address',
  'track.receptionAddressHint':
      'Your USDT will be sent to this address after payment confirmation.',
  'track.mmInstruction':
      'Approve the Mobile Money payment on your phone. Status will update automatically.',
  'track.failureReason': 'Failure reason',
  'track.message': 'Message',
  'track.demoSection': 'Demo mode',
  'track.simulateSuccess': 'Simulate successful payment',
  'track.simulateFailure': 'Simulate failure',
  'track.simulationSent': 'Simulation sent. Refreshing status...',
  'track.simulationFailed': 'Unable to simulate: {message}',
  'track.pollError': 'Last update failed: {message}',
  'track.referenceMissing': 'Missing reference.',
  'status.UNKNOWN': 'Unknown status',
  'status.PENDING': 'Pending',
  'status.AWAITING_DEPOSIT': 'Awaiting deposit',
  'status.DEPOSIT_DETECTED': 'Deposit detected',
  'status.DEPOSIT_CONFIRMED': 'Deposit confirmed',
  'status.PAYMENT_PROCESSING': 'Payout processing',
  'status.AWAITING_MOBILE_MONEY_PAYMENT': 'Awaiting Mobile Money payment',
  'status.MOBILE_MONEY_PAYMENT_DETECTED': 'Mobile Money payment detected',
  'status.MOBILE_MONEY_PAYMENT_CONFIRMED': 'Mobile Money payment confirmed',
  'status.CRYPTO_PAYOUT_PROCESSING': 'Crypto payout processing',
  'status.COMPLETED': 'Completed',
  'status.FAILED': 'Failed',
  'status.EXPIRED': 'Expired',
  'status.CANCELLED': 'Cancelled',
  'status.REFUNDED': 'Refunded',
  'error.network':
      'Unable to reach the server. Check your connection and try again.',
  'error.timeout': 'The server is taking too long to respond. Please try again.',
  'error.badRequest':
      'Invalid request. Please check the information entered.',
  'error.blacklisted':
      'Operation refused: this number or address is blocked for security reasons.',
  'error.forbidden': 'You are not allowed to perform this operation.',
  'error.notFound':
      'Resource not found. The reference or operation does not exist.',
  'error.idempotency':
      'An identical request is already in progress or the idempotency key was reused with different content. Please try again.',
  'error.rateLimit':
      'Too many requests sent. Please wait a moment before trying again.',
  'error.unavailable':
      'Service temporarily unavailable. Please try again shortly.',
  'error.server': 'The server encountered an error. Please try again.',
  'error.unexpected': 'An unexpected error occurred. Please try again.',
  'error.invalidResponse': 'Unexpected server response.',
  'error.invalidReceptionAddress':
      'Invalid receiving address for this network. Check it and try again.',
  'error.unsupportedPhone':
      'This phone number is not supported by the service.',
  'error.amountRange': 'Amount must be between 100 and 200,000 XOF.',
  'error.amountTooLow':
      'Amount is too low to cover the fee and network costs.',
  'error.mockUnavailable':
      'Simulation unavailable: backend is not running the mock-mm profile or the operation is not ready yet.',
  'faq.title': 'FAQ',
  'faq.q1': 'How long does crypto confirmation take?',
  'faq.a1':
      'Timing depends on the network and required confirmations. Once the deposit is detected, tracking updates automatically every 5 seconds until the final status.',
  'faq.q2': 'How are fees and the exchange rate calculated?',
  'faq.a2':
      'The quote shows the applied rate, estimated network fee, fee and net payout. The rate is locked when the transaction is initiated.',
  'faq.q3': 'Which networks are supported?',
  'faq.a3':
      'USDT-TRC20 and USDT-BEP20 networks are offered when active.',
  'faq.q4': 'What should I do if my transaction stays pending?',
  'faq.a4':
      'Check that the exact amount and deposit address were used. If the status does not change, copy the KAL-XXXXXXXX reference and contact the administrator.',
  'faq.q5': 'Why keep the unique KAL-... reference?',
  'faq.a5':
      'The KAL-XXXXXXXX reference uniquely identifies your operation. It is essential to track the transaction or get help from support.',
  'about.title': 'About',
  'about.intro':
      'The platform makes it easy to move value between Mobile Money and cryptocurrencies, without creating an account.',
  'about.flow1Title': 'Flow 1: Crypto → Mobile Money',
  'about.flow1Text':
      'You send USDT to the generated deposit address, then the amount is paid out in XOF to the recipient Mobile Money number.',
  'about.flow2Title': 'Flow 2: Mobile Money → Crypto',
  'about.flow2Text':
      'You pay in XOF from your Mobile Money account and receive the net USDT at your chosen crypto address.',
  'support.title': 'Help & Support',
  'support.instructions':
      'For any issue, keep your unique KAL-XXXXXXXX reference and give it to our support team. It allows your operation to be found and tracked.',
  'support.trackButton': 'Track a transaction',
  'support.contactTitle': 'Contact',
  'support.contactNote':
      'For any question about an ongoing operation, include the transaction reference.',
  'terms.title': 'Terms / Security',
  'terms.noAccountTitle': 'Use without account creation',
  'terms.noAccountText':
      'No account or password is required: each operation is identified by its unique reference and tracked live.',
  'terms.addressTitle': 'Address verification',
  'terms.addressText':
      'The receiving address is verified server-side before funds are sent. Check it carefully: a wrong address may lead to permanent loss.',
  'terms.idempotencyTitle': 'Initiation idempotency',
  'terms.idempotencyText':
      'Each initiation uses a unique idempotency key reused when retrying the same payload, preventing duplicate debits.',
  'terms.traceabilityTitle': 'Traceability',
  'terms.traceabilityText':
      'Every step of the operation is recorded and can be looked up by reference. Keep your KAL-XXXXXXXX reference for tracking or support requests.',
};
