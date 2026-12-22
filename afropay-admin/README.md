# MONEXA Admin (Angular 18)

Console d'administration de la passerelle USDT ↔ Mobile Money (Togo).

## Démarrage
```bash
npm install
npm start        # http://localhost:4200
```
Prérequis : Node 18.19+ ou 20+.

## Mode démo / mode réel
`src/environments/environment.development.ts` : `useMock: true` fonctionne sans back-end
(comptes : admin@, finance@, ops@, support@, audit@ `monexa.tg`, mot de passe `Admin@2026`, code 2FA `123456`).
Pour le vrai back-end : `useMock: false` et `apiBaseUrl: 'http://localhost:8080/api/v1'`.

## À adapter côté intégration
- Les réponses de liste sont lues comme des tableaux simples. Si l'API renvoie une page Spring (`content`), adapter `AdminApiService`.
- Les noms de champs JSON des modèles (`core/models`) sont des hypothèses à valider contre les DTO Spring.
- Les rôles RBAC par écran sont définis dans `app.routes.ts` et `sidebar.component.ts`. Le serveur reste l'autorité.
- Les calculs de `core/models/finance.ts` sont indicatifs (simulateur). Le serveur fait foi.
- Sens débit/crédit du grand livre : à valider par la comptabilité.
