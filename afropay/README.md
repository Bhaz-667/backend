# AfroPay (application mobile Flutter)

Application mobile AfroPay : transferts **Crypto → Mobile Money** et **Mobile Money → Crypto**, suivi de transaction en direct, FAQ, support et pages d'information. Le nom de package Dart reste `kalos_app` pour ne pas casser les imports existants.

## Branding et assets

Les visuels de marque sont déclarés dans `pubspec.yaml` (`assets/brand/`) et utilisés via `Image.asset` :

- `assets/brand/logo_afropay_lockup.png` : en-tête de l'accueil ;
- `assets/brand/mark_circle_dark.png` : en-tête du drawer ;
- `assets/brand/splash_mark.png` : splash Flutter (`lib/main.dart`) et splash natif Android ;
- `assets/brand/app_icon_foreground.png` : icône adaptative Android et marque de la page À propos.

### Icône adaptative Android

- `android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` : adaptive-icon (fond `@color/ic_launcher_background` = `#061A3A`, foreground `@mipmap/ic_launcher_foreground`).
- `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_foreground.png` : déclinaisons de `app_icon_foreground.png` (108dp).
- `mipmap-*/ic_launcher.png` : icônes héritées (48dp) composées sur `#061A3A`.

### Splash natif Android

- `res/values/colors.xml` : `splash_background` = `#061A3A`.
- `res/drawable*/launch_background.xml` : fond `#061A3A` + `splash_mark.png` centré (`drawable-*/splash_mark.png`).
- `res/values-v31/styles.xml` et `values-night-v31/styles.xml` : splash Android 12+ (`windowSplashScreenBackground` = `#061A3A`, icône `splash_mark`).

## Backend et réseau (étapes 2/3)

- URL de base par défaut : `http://127.0.0.1:8080`, préfixes d'API `/api/v1/...`.
- Sur appareil Android physique : `adb reverse tcp:8080 tcp:8080`.
- Sur émulateur Android : `flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080`.
- Autre backend : `flutter run --dart-define=API_BASE_URL=https://xxxx.ngrok-free.app`.
- Le HTTP en clair est autorisé uniquement en debug via `android/app/src/debug/res/xml/network_security_config.xml`.
- En cas d'échec, l'UI affiche un message technique concis (code HTTP / exception / méthode + URL) avec un bouton **Réessayer**.

## Commandes utiles

```bash
flutter pub get
flutter analyze
flutter test
flutter run
```
