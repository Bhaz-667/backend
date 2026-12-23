import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, of, throwError, delay, tap, switchMap, map, finalize, shareReplay } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AdminUser, LoginRequest, LoginResponse, Role, TokenResponse, TotpEnrollmentResponse
} from '../models';
import { can, Permission } from '../rbac';

const KEY = 'monexa.session';
const ADMIN_AUTH = () => `${environment.apiBaseUrl}/admin/auth`;

interface StoredSession {
  accessToken: string;
  refreshToken: string;
  accessTokenExpiresAt?: string;
  refreshTokenExpiresAt?: string;
  user: AdminUser | null;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private _user = signal<AdminUser | null>(null);
  private _token = signal<string | null>(null);
  private _refreshToken = signal<string | null>(null);
  private _accessTokenExpiresAt = signal<string | null>(null);
  private _refreshTokenExpiresAt = signal<string | null>(null);

  /** Un seul refresh en vol : les appelants concurrents partagent la même requête. */
  private refreshInFlight$: Observable<string> | null = null;

  readonly user = this._user.asReadonly();
  readonly token = this._token.asReadonly();
  readonly isAuthenticated = computed(() => !!this._token());

  constructor() {
    try {
      const raw = sessionStorage.getItem(KEY);
      if (raw) {
        const s = JSON.parse(raw) as StoredSession;
        if (s.accessToken) {
          this._token.set(s.accessToken);
          this._refreshToken.set(s.refreshToken ?? null);
          this._accessTokenExpiresAt.set(s.accessTokenExpiresAt ?? null);
          this._refreshTokenExpiresAt.set(s.refreshTokenExpiresAt ?? null);
          this._user.set(s.user ? this.normalizeUser(s.user) : null);
        }
      }
    } catch { /* session illisible : ignorée */ }
  }

  hasRole(...roles: Role[]): boolean {
    const u = this._user();
    return !!u && roles.some(r => u.roles.includes(r));
  }

  /** Vérifie une permission métier alignée sur les @PreAuthorize du back-end. */
  can(permission: Permission): boolean {
    return can(this._user()?.roles, permission);
  }

  login(req: LoginRequest): Observable<LoginResponse> {
    if (environment.useMock) {
      return this.mockLogin(req);
    }
    return this.http.post<LoginResponse>(`${ADMIN_AUTH()}/login`, req).pipe(
      switchMap(r => {
        if (r.status === 'AUTHENTICATED' && r.tokens) {
          return this.establishSession(r.tokens).pipe(map(() => r));
        }
        return of(r);
      })
    );
  }

  beginTotpEnrollment(enrollmentToken: string): Observable<TotpEnrollmentResponse> {
    if (environment.useMock) {
      return of({ secret: 'JBSWY3DPEHPK3PXP', otpAuthUri: 'otpauth://totp/AFROPAY:demo?secret=JBSWY3DPEHPK3PXP&issuer=AFROPAY' }).pipe(delay(200));
    }
    return this.http.post<TotpEnrollmentResponse>(
      `${ADMIN_AUTH()}/totp/enroll/begin`,
      {},
      { headers: this.enrollmentHeaders(enrollmentToken) }
    );
  }

  confirmTotpEnrollment(enrollmentToken: string, code: string): Observable<TokenResponse> {
    if (environment.useMock) {
      const tokens: TokenResponse = {
        tokenType: 'Bearer',
        accessToken: 'mock.jwt.enrolled',
        refreshToken: 'mock.refresh.enrolled'
      };
      return of(tokens).pipe(delay(200), switchMap(t =>
        this.establishMockSession(t).pipe(map(() => t))));
    }
    return this.http.post<TokenResponse>(
      `${ADMIN_AUTH()}/totp/enroll/confirm`,
      { code },
      { headers: this.enrollmentHeaders(enrollmentToken) }
    ).pipe(switchMap(t => this.establishSession(t).pipe(map(() => t))));
  }

  /** Charge le profil connecté depuis /admin/auth/me. */
  loadProfile(): Observable<AdminUser> {
    return this.http.get<AdminUser>(`${ADMIN_AUTH()}/me`).pipe(
      map(u => this.normalizeUser(u)),
      tap(u => {
        this._user.set(u);
        this.saveSession();
      })
    );
  }

  /**
   * Renouvelle l'access token via le refresh token (rotation).
   * Tous les appels concurrents attendent le même refresh en cours.
   */
  refreshAccessToken(): Observable<string> {
    const refreshToken = this._refreshToken();
    if (!refreshToken) {
      return throwError(() => new Error('Aucun refresh token disponible.'));
    }
    if (!this.refreshInFlight$) {
      this.refreshInFlight$ = this.http.post<TokenResponse>(`${ADMIN_AUTH()}/refresh`, { refreshToken }).pipe(
        tap(t => this.applyTokens(t)),
        map(t => t.accessToken),
        finalize(() => { this.refreshInFlight$ = null; }),
        shareReplay(1)
      );
    }
    return this.refreshInFlight$;
  }

  logout(redirect = true): void {
    const refreshToken = this._refreshToken();
    if (refreshToken && !environment.useMock) {
      this.http.post<void>(`${ADMIN_AUTH()}/logout`, { refreshToken }).subscribe({ error: () => { /* déconnexion locale garantie */ } });
    }
    this.clearSession();
    if (redirect) void this.router.navigate(['/login']);
  }

  private enrollmentHeaders(enrollmentToken: string): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${enrollmentToken}` });
  }

  private establishSession(tokens: TokenResponse): Observable<AdminUser> {
    this.applyTokens(tokens);
    return this.loadProfile();
  }

  private applyTokens(tokens: TokenResponse): void {
    this._token.set(tokens.accessToken);
    this._refreshToken.set(tokens.refreshToken);
    this._accessTokenExpiresAt.set(tokens.accessTokenExpiresAt ?? null);
    this._refreshTokenExpiresAt.set(tokens.refreshTokenExpiresAt ?? null);
    this.saveSession();
  }

  private saveSession(): void {
    const token = this._token();
    if (!token) return;
    const s: StoredSession = {
      accessToken: token,
      refreshToken: this._refreshToken() ?? '',
      accessTokenExpiresAt: this._accessTokenExpiresAt() ?? undefined,
      refreshTokenExpiresAt: this._refreshTokenExpiresAt() ?? undefined,
      user: this._user()
    };
    sessionStorage.setItem(KEY, JSON.stringify(s));
  }

  private clearSession(): void {
    this._token.set(null);
    this._refreshToken.set(null);
    this._accessTokenExpiresAt.set(null);
    this._refreshTokenExpiresAt.set(null);
    this._user.set(null);
    this.refreshInFlight$ = null;
    sessionStorage.removeItem(KEY);
  }

  private normalizeUser(u: AdminUser): AdminUser {
    return {
      ...u,
      roles: Array.isArray(u.roles) ? u.roles : []
    };
  }

  // -------------------------------------------------------------------------
  // Mode mock optionnel (environment.useMock=true)
  // -------------------------------------------------------------------------

  private mockLogin(req: LoginRequest): Observable<LoginResponse> {
    const mockUsers: Record<string, AdminUser> = {
      'admin@afropay.tg': { id: 'u1', email: 'admin@afropay.tg', fullName: 'Awa K. (Super admin)', roles: ['SUPER_ADMIN'] },
      'finance@afropay.tg': { id: 'u2', email: 'finance@afropay.tg', fullName: 'Kossi A. (Finance)', roles: ['FINANCE_OPERATOR'] },
      'compliance@afropay.tg': { id: 'u3', email: 'compliance@afropay.tg', fullName: 'Mawuli D. (Conformité)', roles: ['COMPLIANCE_OFFICER'] },
      'support@afropay.tg': { id: 'u4', email: 'support@afropay.tg', fullName: 'Efua T. (Support)', roles: ['SUPPORT_READ_ONLY'] }
    };
    const u = mockUsers[req.email.trim().toLowerCase()];
    if (!u || req.password !== 'Admin@2026') {
      return throwError(() => ({ status: 401, error: { message: 'Identifiants invalides.' } }));
    }
    if (!req.totpCode) {
      return of<LoginResponse>({ status: 'TOTP_REQUIRED' }).pipe(delay(200));
    }
    if (req.totpCode !== '123456') {
      return throwError(() => ({ status: 401, error: { message: 'Code TOTP invalide.' } }));
    }
    const tokens: TokenResponse = {
      tokenType: 'Bearer',
      accessToken: 'mock.jwt.' + u.id,
      refreshToken: 'mock.refresh.' + u.id
    };
    return of<LoginResponse>({ status: 'AUTHENTICATED', tokens }).pipe(
      delay(200),
      tap(() => { this.applyTokens(tokens); this._user.set(u); this.saveSession(); })
    );
  }

  private establishMockSession(tokens: TokenResponse): Observable<AdminUser> {
    this.applyTokens(tokens);
    const u: AdminUser = { id: 'enrolled', email: 'admin@afropay.tg', fullName: 'Admin enrolé', roles: ['SUPER_ADMIN'] };
    this._user.set(u);
    this.saveSession();
    return of(u);
  }
}
