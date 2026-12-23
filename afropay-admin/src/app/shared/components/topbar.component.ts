import { Component, computed, inject } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { AuthService } from '../../core/services/auth.service';
import { primaryRole, roleLabel, ROLE_DEFINITIONS } from '../../core/rbac';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-topbar', standalone: true, imports: [ButtonModule],
  template: `
  <header class="topbar">
    <div class="left">
      <span class="console-label">Console d'administration</span>
      @if (mock) { <span class="env-tag">Démo</span> }
      @if (primary(); as role) {
        <span class="role-pill" [class]="'role-pill tone-' + tone(role)">{{ label(role) }}</span>
      }
    </div>
    <div class="right">
      <div class="user">
        <strong>{{ auth.user()?.fullName ?? auth.user()?.email }}</strong>
        <small>{{ auth.user()?.email }}</small>
      </div>
      <span class="user-sep" aria-hidden="true"></span>
      <p-button
        styleClass="logout-btn"
        icon="pi pi-sign-out"
        label="Déconnexion"
        [text]="true"
        size="small"
        (onClick)="auth.logout()" />
    </div>
  </header>`,
  styles: [`
  :host { display: block; position: sticky; top: 0; z-index: 20; }
  .topbar {
    height: var(--topbar-h);
    padding: 0 28px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    background: rgba(255, 255, 255, .96);
    backdrop-filter: blur(8px);
    border-bottom: 1px solid var(--border);
  }
  .left, .right { display: flex; align-items: center; gap: 10px; min-width: 0; }
  .console-label { color: var(--text-secondary); font-size: 12.5px; font-weight: 600; }
  .env-tag {
    padding: 1px 6px; border-radius: 5px; font-size: 10px; font-weight: 700;
    color: var(--warn); background: var(--warn-bg); border: 1px solid var(--warn-border);
  }
  .role-pill {
    padding: 2px 8px; border-radius: 999px;
    font-size: 10.5px; font-weight: 650;
    border: 1px solid var(--border); color: var(--text-secondary); background: var(--surface-subtle);
    white-space: nowrap;
  }
  .role-pill.tone-navy { color: var(--brand); border-color: #d4dee8; background: #f3f7fb; }
  .role-pill.tone-blue { color: var(--accent); border-color: var(--info-border); background: var(--info-bg); }
  .role-pill.tone-violet { color: #5b4b7a; border-color: #e2daee; background: #f7f4fb; }
  .user { display: flex; flex-direction: column; text-align: right; line-height: 1.25; min-width: 0; }
  .user strong { font-size: 12.5px; font-weight: 650; color: var(--text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 240px; }
  .user small { font-size: 10.5px; color: var(--text-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 240px; }
  .user-sep { width: 1px; height: 22px; background: var(--border); }
  @media (max-width: 900px) { .topbar { padding: 0 16px; } .console-label { display: none; } .user small { display: none; } }
  @media (max-width: 560px) { .user { display: none; } .user-sep { display: none; } }
  `]
})
export class TopbarComponent {
  auth = inject(AuthService);
  mock = environment.useMock;
  primary = computed(() => primaryRole(this.auth.user()?.roles));

  label(role: string): string { return roleLabel(role); }
  tone(role: string): string { return ROLE_DEFINITIONS[role as keyof typeof ROLE_DEFINITIONS]?.tone ?? 'slate'; }
}
