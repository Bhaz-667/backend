export const environment = {
  production: true,
  /** true = données fictives en mémoire (aucun back-end requis). false = appels HTTP réels. */
  useMock: false,
  /** Simulateur Mobile Money désactivé en production. */
  demoMockEnabled: false,
  apiBaseUrl: '/api/v1'
};
