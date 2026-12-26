/// Configuration centralisée de l'application AfroPay.
///
/// Surchargeable au build :
///   flutter run --dart-define=API_BASE_URL=https://xxxx.ngrok-free.app
///   flutter run --dart-define=DEMO_MOCK_ENABLED=false
class AppConfig {
  AppConfig._();

  /// Par défaut 127.0.0.1:8080 pour fonctionner sur Android physique via
  /// `adb reverse tcp:8080 tcp:8080` (USB, Wi-Fi ou données mobiles).
  /// Sur émulateur Android, utiliser `--dart-define=API_BASE_URL=http://10.0.2.2:8080`.
  static const String apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://127.0.0.1:8080',
  );

  /// Affiche les boutons de simulation Mobile Money (backend mock-mm).
  /// À désactiver en production via `--dart-define=DEMO_MOCK_ENABLED=false`.
  static const bool demoMockEnabled = bool.fromEnvironment(
    'DEMO_MOCK_ENABLED',
    defaultValue: true,
  );

  static String get normalizedBaseUrl {
    var value = apiBaseUrl.trim();
    while (value.endsWith('/')) {
      value = value.substring(0, value.length - 1);
    }
    return value;
  }

  static bool get isNgrok => apiBaseUrl.toLowerCase().contains('ngrok');

  /// En-têtes communs à tous les appels API.
  static Map<String, String> get defaultHeaders => {
        'Accept': 'application/json',
        'Content-Type': 'application/json',
        if (isNgrok) 'ngrok-skip-browser-warning': 'true',
      };
}
