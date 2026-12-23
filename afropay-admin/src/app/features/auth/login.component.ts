import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { AuthService } from '../../core/services/auth.service';
import { TotpEnrollmentResponse } from '../../core/models';
import { environment } from '../../../environments/environment';

type Step = 'credentials' | 'totp' | 'enroll';

@Component({
  selector: 'app-login', standalone: true,
  imports: [FormsModule, ButtonModule, InputTextModule, PasswordModule],
  template: `
  <div class="auth-page">
    <aside class="auth-brand">
      <div class="brand-top">
        <span class="mark">A</span>
        <div><strong>AFROPAY</strong><small>Console d'administration</small></div>
      </div>
      <div class="brand-copy">
        <span class="eyebrow">Back-office financier</span>
        <h1>Supervision des flux USDT et Mobile Money.</h1>
        <p>Résolution des transactions, contrôle des liquidités et gouvernance des paramètres sensibles.</p>
      </div>
      <ul class="security-points">
        <li><i class="pi pi-shield"></i><span>Authentification renforcée par TOTP obligatoire</span></li>
        <li><i class="pi pi-lock"></i><span>Actions financières restreintes et journalisées</span></li>
        <li><i class="pi pi-chart-line"></i><span>Devises FCFA et USDT présentées séparément</span></li>
      </ul>
      <small class="brand-foot">Accès strictement réservé aux administrateurs autorisés.</small>
    </aside>

    <main class="auth-panel">
      <div class="auth-card">
        <div class="card-head">
          <span class="eyebrow">Espace sécurisé</span>
          <h2>
            @if (step() === 'credentials') { Connexion administrateur }
            @else if (step() === 'totp') { Validation 2FA }
            @else { Enrôlement TOTP }
          </h2>
          <p>Utilisez votre compte back-office pour accéder à la console.</p>
        </div>

        @if (error()) { <div class="banner bad" role="alert">{{ error() }}</div> }

        @if (step() === 'credentials') {
          <div class="form-stack">
            <div class="field">
              <label for="e">Adresse e-mail</label>
              <input id="e" pInputText [(ngModel)]="email" autocomplete="username" placeholder="prenom.nom@afropay.tg" (keyup.enter)="submit()" />
            </div>
            <div class="field">
              <label for="p">Mot de passe</label>
              <p-password inputId="p" [(ngModel)]="password" [feedback]="false" [toggleMask]="true" styleClass="w" inputStyleClass="w" (keyup.enter)="submit()" />
            </div>
          </div>
        }

        @if (step() === 'totp') {
          <div class="banner info">
            Mot de passe validé. Saisissez le code à 6 chiffres généré par votre application d'authentification.
          </div>
          <div class="field">
            <label for="t">Code TOTP</label>
            <input id="t" pInputText class="mono otp-input" maxlength="6" inputmode="numeric" autocomplete="one-time-code" [(ngModel)]="totp" placeholder="000000" (keyup.enter)="submit()" />
          </div>
        }

        @if (step() === 'enroll') {
          <div class="banner warn">
            <div>
              <strong>Enrôlement TOTP obligatoire.</strong>
              Générez un secret, ajoutez-le dans votre application d'authentification, puis confirmez avec un premier code à 6 chiffres.
            </div>
          </div>
          @if (enrollment(); as en) {
            <div class="form-stack">
              <div class="field">
                <label>Secret à ajouter manuellement</label>
                <input pInputText class="mono" readonly [value]="en.secret" />
              </div>
              <div class="field">
                <label>URI otpauth</label>
                <input pInputText class="mono" readonly [value]="en.otpAuthUri" />
              </div>
              @if (enrollmentExpiresAt()) {
                <p class="hint">Jeton d'enrôlement valable jusqu'au : {{ enrollmentExpiresAt() }}</p>
              }
              <div class="field">
                <label for="c">Premier code à 6 chiffres</label>
                <input id="c" pInputText class="mono otp-input" maxlength="6" inputmode="numeric" autocomplete="one-time-code" [(ngModel)]="totp" placeholder="000000" (keyup.enter)="submit()" />
              </div>
            </div>
          } @else {
            <p class="loading-line"><i class="pi pi-spin pi-spinner"></i> Génération du secret TOTP en cours…</p>
          }
        }

        <div class="actions">
          @if (step() === 'enroll') {
            <p-button label="Confirmer l'enrôlement" icon="pi pi-check" [loading]="loading()" [disabled]="!enrollment() || totp.length !== 6" styleClass="w" (onClick)="submit()" />
            <p-button label="Annuler" severity="secondary" [text]="true" [disabled]="loading()" (onClick)="backToCredentials()" />
          } @else {
            <p-button
              [label]="step() === 'totp' ? 'Valider le code' : 'Se connecter'"
              [icon]="step() === 'totp' ? 'pi pi-shield' : 'pi pi-arrow-right'"
              [loading]="loading()"
              styleClass="w"
              (onClick)="submit()" />
            @if (step() === 'totp') {
              <p-button label="Revenir aux identifiants" severity="secondary" [text]="true" (onClick)="backToCredentials()" />
            }
          }
        </div>

        @if (mock) {
          <p class="mock-hint">
            Démo : admin&#64;afropay.tg / finance&#64;afropay.tg / compliance&#64;afropay.tg / support&#64;afropay.tg<br>
            Mot de passe <span class="mono">Admin&#64;2026</span> — code <span class="mono">123456</span>
          </p>
        }
      </div>
    </main>
  </div>`,
  styles: [`
  :host { display: block; min-height: 100vh; background: var(--bg-app); }
  .auth-page { min-height: 100vh; display: grid; grid-template-columns: minmax(360px, 480px) minmax(0, 1fr); }
  .auth-brand {
    background: var(--brand);
    color: #e2e8f0;
    padding: 34px 38px;
    display: flex;
    flex-direction: column;
    position: relative;
    overflow: hidden;
  }
  .auth-brand::after {
    content: '';
    position: absolute;
    width: 360px; height: 360px;
    right: -150px; bottom: -140px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(255,255,255,.08), transparent 68%);
    pointer-events: none;
  }
  .brand-top { display: flex; align-items: center; gap: 10px; }
  .mark {
    width: 32px; height: 32px; border-radius: 8px;
    display: grid; place-items: center;
    background: rgba(255,255,255,.1);
    border: 1px solid rgba(255,255,255,.16);
    color: #fff; font-weight: 700;
  }
  .brand-top strong { display: block; font-size: 14px; letter-spacing: .06em; color: #fff; }
  .brand-top small { display: block; font-size: 10px; color: rgba(226,232,240,.58); }
  .brand-copy { margin-top: auto; margin-bottom: 28px; }
  .brand-copy .eyebrow { color: rgba(226,232,240,.55); font-size: 10px; font-weight: 700; letter-spacing: .12em; text-transform: uppercase; }
  .brand-copy h1 { margin-top: 10px; color: #fff; font-size: 29px; line-height: 1.2; letter-spacing: -0.03em; font-weight: 650; }
  .brand-copy p { margin-top: 12px; color: rgba(226,232,240,.68); font-size: 13px; line-height: 1.65; max-width: 340px; }
  .security-points { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 10px; position: relative; z-index: 1; }
  .security-points li { display: flex; gap: 9px; align-items: center; color: rgba(226,232,240,.78); font-size: 12px; }
  .security-points i { font-size: 12px; color: rgba(226,232,240,.65); width: 16px; }
  .brand-foot { margin-top: 28px; color: rgba(226,232,240,.38); font-size: 10.5px; }
  .auth-panel { display: grid; place-items: center; padding: 40px 28px; }
  .auth-card {
    width: min(440px, 100%);
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 14px;
    box-shadow: var(--shadow-sm);
    padding: 28px;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }
  .card-head .eyebrow { display: block; margin-bottom: 5px; color: var(--text-muted); font-size: 10px; font-weight: 700; letter-spacing: .1em; text-transform: uppercase; }
  .card-head h2 { font-size: 20px; font-weight: 700; letter-spacing: -0.025em; }
  .card-head p { margin-top: 5px; color: var(--text-muted); font-size: 12.5px; }
  .form-stack { display: flex; flex-direction: column; gap: 13px; }
  .otp-input { letter-spacing: .22em; font-size: 16px !important; text-align: center; }
  .actions { display: flex; flex-direction: column; gap: 7px; margin-top: 2px; }
  .loading-line { display: flex; align-items: center; gap: 8px; color: var(--text-muted); font-size: 12.5px; padding: 6px 0; }
  .hint { color: var(--text-muted); font-size: 11.5px; }
  .mock-hint { margin: 2px 0 0; padding-top: 12px; border-top: 1px solid var(--border); font-size: 11.5px; color: var(--text-muted); line-height: 1.7; }
  ::ng-deep .p-button.w { width: 100%; }
  @media (max-width: 880px) {
    .auth-page { grid-template-columns: 1fr; }
    .auth-brand { padding: 22px 24px; }
    .brand-copy { margin: 26px 0 18px; }
    .brand-copy h1 { font-size: 23px; }
    .security-points, .brand-foot { display: none; }
    .auth-panel { padding: 22px 16px 36px; align-items: start; }
  }
  `]
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  mock = environment.useMock;
  email = '';
  password = '';
  totp = '';

  step = signal<Step>('credentials');
  enrollment = signal<TotpEnrollmentResponse | null>(null);
  enrollmentToken = signal('');
  enrollmentExpiresAt = signal<string | null>(null);
  loading = signal(false);
  error = signal('');

  submit(): void {
    this.error.set('');
    if (this.step() === 'enroll') {
      this.confirmEnrollment();
      return;
    }
    if (this.step() === 'credentials' && (!this.email.trim() || !this.password)) {
      this.error.set('Saisissez votre e-mail et votre mot de passe.');
      return;
    }
    if (this.step() === 'totp' && !/^\d{6}$/.test(this.totp)) {
      this.error.set('Le code doit contenir 6 chiffres.');
      return;
    }
    this.loading.set(true);
    this.auth.login({
      email: this.email.trim(),
      password: this.password,
      totpCode: this.step() === 'totp' ? this.totp : undefined
    }).subscribe({
      next: r => {
        if (r.status === 'TOTP_REQUIRED') {
          this.loading.set(false);
          this.step.set('totp');
          this.totp = '';
          return;
        }
        if (r.status === 'ENROLLMENT_REQUIRED') {
          if (!r.enrollmentToken) {
            this.loading.set(false);
            this.error.set("Le serveur n'a pas fourni de jeton d'enrôlement.");
            return;
          }
          this.enrollmentToken.set(r.enrollmentToken);
          this.enrollmentExpiresAt.set(r.enrollmentTokenExpiresAt ?? null);
          this.step.set('enroll');
          this.beginEnrollment(r.enrollmentToken);
          return;
        }
        this.loading.set(false);
        void this.router.navigate(['/dashboard']);
      },
      error: (e: { error?: { message?: string } }) => {
        this.loading.set(false);
        const message = e.error?.message ?? 'Connexion impossible. Vérifiez vos identifiants.';
        this.error.set(message);
      }
    });
  }

  private beginEnrollment(token: string): void {
    this.loading.set(true);
    this.error.set('');
    this.auth.beginTotpEnrollment(token).subscribe({
      next: e => {
        this.loading.set(false);
        this.enrollment.set(e);
      },
      error: (err: { error?: { message?: string } }) => {
        this.loading.set(false);
        this.enrollment.set(null);
        this.error.set(err.error?.message ?? "Impossible de démarrer l'enrôlement TOTP.");
      }
    });
  }

  private confirmEnrollment(): void {
    if (!/^\d{6}$/.test(this.totp)) {
      this.error.set('Le code doit contenir 6 chiffres.');
      return;
    }
    const token = this.enrollmentToken();
    if (!token) {
      this.error.set("Jeton d'enrôlement manquant.");
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.auth.confirmTotpEnrollment(token, this.totp).subscribe({
      next: () => {
        this.loading.set(false);
        void this.router.navigate(['/dashboard']);
      },
      error: (err: { error?: { message?: string } }) => {
        this.loading.set(false);
        this.error.set(err.error?.message ?? "Code invalide ou jeton d'enrôlement expiré.");
      }
    });
  }

  backToCredentials(): void {
    this.step.set('credentials');
    this.enrollment.set(null);
    this.enrollmentToken.set('');
    this.enrollmentExpiresAt.set(null);
    this.totp = '';
    this.password = '';
    this.error.set('');
  }
}
