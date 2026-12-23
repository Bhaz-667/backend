export const environment = {
  production: false,
  /** true = données fictives en mémoire (aucun back-end requis). false = appels HTTP réels. */
  useMock: false,
  /** true = affiche le panneau de simulation Mobile Money (profil back-end `mock-mm` requis). */
  demoMockEnabled: true,
  apiBaseUrl: 'http://localhost:8080/api/v1'
};
