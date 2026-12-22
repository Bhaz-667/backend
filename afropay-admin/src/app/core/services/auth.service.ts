import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, of, throwError, delay, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminUser, LoginRequest, LoginResponse, Role } from '../models';

const DEMO: Record<string, AdminUser> = {
  'admin@monexa.tg': { id: 'u1', email: 'admin@monexa.tg', displayName: 'Awa K. (Super admin)', role: 'SUPER_ADMIN' },
  'finance@monexa.tg': { id: 'u2', email: 'finance@monexa.tg', displayName: 'Kossi A. (Finance)', role: 'FINANCE_ADMIN' },
  'ops@monexa.tg': { id: 'u3', email: 'ops@monexa.tg', displayName: 'Mawuli D. (Opérations)', role: 'OPS_AGENT' },
  'support@monexa.tg': { id: 'u4', email: 'support@monexa.tg', displayName: 'Efua T. (Support)', role: 'SUPPORT_AGENT' },
  'audit@monexa.tg': { id: 'u5', email: 'audit@monexa.tg', displayName: 'Yao S. (Auditeur)', role: 'AUDITOR' }
};
const KEY = 'monexa.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private _user = signal<AdminUser | null>(null);
  private _token = signal<string | null>(null);
  readonly user = this._user.asReadonly();
  readonly token = this._token.asReadonly();
  readonly isAuthenticated = computed(() => !!this._token());

  constructor() {
    try {
      const raw = sessionStorage.getItem(KEY);
      if (raw) { const s = JSON.parse(raw) as { token: string; user: AdminUser }; this._token.set(s.token); this._user.set(s.user); }
    } catch { /* session illisible : ignorée */ }
  }

  hasRole(...roles: Role[]): boolean { const u = this._user(); return !!u && roles.includes(u.role); }

  login(req: LoginRequest): Observable<LoginResponse> {
    if (environment.useMock) {
      const u = DEMO[req.email.trim().toLowerCase()];
      if (!u || req.password !== 'Admin@2026') return throwError(() => ({ status: 401, error: { message: 'Identifiants invalides.' } }));
      if (!req.totpCode) return of<LoginResponse>({ requiresTotp: true }).pipe(delay(300));
      if (req.totpCode !== '123456') return throwError(() => ({ status: 401, error: { message: 'Code TOTP invalide.' } }));
      return of<LoginResponse>({ accessToken: 'mock.jwt.' + u.id, refreshToken: 'mock.refresh', user: u }).pipe(delay(300), tap(r => this.setSession(r)));
    }
    return this.http.post<LoginResponse>(`${environment.apiBaseUrl}/admin/auth/login`, req).pipe(tap(r => this.setSession(r)));
  }

  private setSession(r: LoginResponse): void {
    if (!r.accessToken || !r.user) return;
    this._token.set(r.accessToken); this._user.set(r.user);
    sessionStorage.setItem(KEY, JSON.stringify({ token: r.accessToken, user: r.user }));
  }

  logout(): void {
    this._token.set(null); this._user.set(null); sessionStorage.removeItem(KEY);
    void this.router.navigate(['/login']);
  }
}
