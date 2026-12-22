import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { AuthService } from '../../core/services/auth.service';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, ButtonModule, InputTextModule, PasswordModule],
  template: `
  <div class="wrap"><div class="card">
    <h1>AFROPAY</h1><p class="sub">Console d’administration · accès réservé</p>
    @if (error()) { <div class="banner bad">{{ error() }}</div> }
    @if (!needTotp()) {
      <div class="field"><label for="e">E-mail</label><input id="e" pInputText [(ngModel)]="email" autocomplete="username" /></div>
      <div class="field" style="margin-top:12px"><label for="p">Mot de passe</label>
        <p-password inputId="p" [(ngModel)]="password" [feedback]="false" [toggleMask]="true" styleClass="w" inputStyleClass="w" /></div>
    } @else {
      <div class="field"><label for="t">Code à 6 chiffres (application d’authentification)</label>
        <input id="t" pInputText class="mono" maxlength="6" [(ngModel)]="totp" (keyup.enter)="submit()" /></div>
    }
    <p-button [label]="needTotp() ? 'Valider le code' : 'Continuer'" [loading]="loading()" styleClass="w" (onClick)="submit()" />
    @if (mock) { <p class="hint">Démo : admin&#64;afropay.tg, finance&#64;afropay.tg, ops&#64;afropay.tg, support&#64;afropay.tg ou audit&#64;afropay.tg<br>Mot de passe <span class="mono">Admin&#64;2026</span> · code <span class="mono">123456</span></p> }
  </div></div>`,
  styles: [`.wrap{min-height:100vh;display:grid;place-items:center;background:linear-gradient(135deg,var(--navy),var(--indigo))}
  .card{background:#fff;border-radius:14px;padding:32px;width:min(420px,92vw);display:flex;flex-direction:column;gap:12px}
  :host ::ng-deep .w{width:100%}.hint{font-size:12px;color:var(--muted);line-height:1.7}`]
})
export class LoginComponent {
  private auth = inject(AuthService); private router = inject(Router);
  mock = environment.useMock;
  email = ''; password = ''; totp = '';
  needTotp = signal(false); loading = signal(false); error = signal('');

  submit(): void {
    this.error.set('');
    if (!this.needTotp() && (!this.email || !this.password)) { this.error.set('Saisissez votre e-mail et votre mot de passe.'); return; }
    if (this.needTotp() && !/^\d{6}$/.test(this.totp)) { this.error.set('Le code doit contenir 6 chiffres.'); return; }
    this.loading.set(true);
    this.auth.login({ email: this.email, password: this.password, totpCode: this.needTotp() ? this.totp : undefined }).subscribe({
      next: r => { this.loading.set(false); if (r.requiresTotp) this.needTotp.set(true); else void this.router.navigate(['/dashboard']); },
      error: (e: { error?: { message?: string } }) => { this.loading.set(false); this.error.set(e.error?.message ?? 'Connexion impossible. Vérifiez vos identifiants.'); }
    });
  }
}