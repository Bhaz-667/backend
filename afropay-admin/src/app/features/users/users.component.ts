import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { MultiSelectModule } from 'primeng/multiselect';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { AdminPage, AdminUserResponse, ALL_ROLES, Role } from '../../core/models';
import { roleLabel } from '../../core/rbac';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

type UserAction = 'ROLES' | 'SUSPEND' | 'REACTIVATE' | 'RESET_TOTP' | 'RESET_PASSWORD';

@Component({
  selector: 'app-users', standalone: true,
  imports: [
    DatePipe, FormsModule, ButtonModule, DialogModule, InputTextModule, InputTextareaModule,
    MultiSelectModule, TableModule, StatusBadgeComponent
  ],
  template: `
  <div class="page">
    <div class="page-header">
      <div>
        <span class="eyebrow">Administration</span>
        <h1 class="page-title">Utilisateurs admin</h1>
        <p class="page-sub">Comptes du back-office, rôles, second facteur et cycle de vie des sessions. Toutes les actions exigent un motif et sont auditées.</p>
      </div>
      @if (canManage()) {
        <div class="header-actions">
          <p-button label="Nouveau compte" icon="pi pi-user-plus" (onClick)="openCreate()" />
        </div>
      }
    </div>

    <div class="permission-note">
      <i class="pi" [class]="canManage() ? 'pi-shield' : 'pi-lock'"></i>
      @if (canManage()) {
        <span><strong>Rôle actif : {{ activeRolesLabel() }}</strong> — création, attribution des rôles, suspension et réinitialisation des comptes autorisées.</span>
      } @else {
        <span><strong>Accès restreint</strong> — la gestion des comptes administrateurs est réservée au rôle SUPER_ADMIN.</span>
      }
    </div>

    @if (canManage()) {
      <section class="panel flush">
        <div class="panel-head">
          <div>
            <div class="panel-title">Comptes back-office</div>
            <div class="panel-sub">{{ page()?.totalElements ?? 0 }} compte{{ (page()?.totalElements ?? 0) > 1 ? 's' : '' }} · triés par création décroissante.</div>
          </div>
          <div class="header-actions">
            <span class="status neutral">Accès SUPER_ADMIN</span>
          </div>
        </div>
        <p-table [value]="page()?.content ?? []" [lazy]="true" [paginator]="true" [rows]="20"
          [totalRecords]="page()?.totalElements ?? 0" [first]="pageIndex() * 20" [loading]="loading()"
          (onLazyLoad)="onLazy($event)" [rowHover]="true" styleClass="p-datatable-sm">
          <ng-template pTemplate="header"><tr>
            <th>E-mail</th><th>Nom complet</th><th>Rôles</th><th>Statut</th><th>TOTP</th>
            <th>Dernière connexion</th><th>Créé le</th><th class="right">Actions</th>
          </tr></ng-template>
          <ng-template pTemplate="body" let-u>
            <tr>
              <td class="mono email">{{ u.email }}</td>
              <td>{{ u.fullName }}</td>
              <td>
                <div class="chip-row">
                  @for (r of u.roles; track r) {
                    <span class="chip" [title]="label(r)">{{ r }}</span>
                  }
                </div>
              </td>
              <td>
                <app-status-badge [status]="u.status" />
                @if (u.lockedUntil) {
                  <div class="lock-note">Verrouillé jusqu'au {{ u.lockedUntil | date:'dd/MM/yy HH:mm' }}</div>
                }
              </td>
              <td>
                <span class="status" [class]="'status ' + (u.totpEnrolled ? 'ok' : 'warn')">
                  {{ u.totpEnrolled ? 'ENRÔLÉ' : 'NON ENRÔLÉ' }}
                </span>
              </td>
              <td class="nowrap num">{{ u.lastLoginAt ? (u.lastLoginAt | date:'dd/MM/yy HH:mm') : '—' }}</td>
              <td class="nowrap num">{{ u.createdAt ? (u.createdAt | date:'dd/MM/yy') : '—' }}</td>
              <td class="right">
                <div class="cell-actions">
                  <p-button label="Rôles" icon="pi pi-shield" size="small" severity="secondary" [text]="true" (onClick)="openAction(u, 'ROLES')" />
                  @if (u.status === 'ACTIVE') {
                    <p-button label="Suspendre" icon="pi pi-ban" size="small" severity="danger" [text]="true" (onClick)="openAction(u, 'SUSPEND')" />
                  } @else {
                    <p-button label="Réactiver" icon="pi pi-check-circle" size="small" severity="success" [text]="true" (onClick)="openAction(u, 'REACTIVATE')" />
                  }
                  <p-button label="TOTP" icon="pi pi-refresh" size="small" severity="secondary" [text]="true" (onClick)="openAction(u, 'RESET_TOTP')" />
                  <p-button label="Mot de passe" icon="pi pi-key" size="small" severity="secondary" [text]="true" (onClick)="openAction(u, 'RESET_PASSWORD')" />
                </div>
              </td>
            </tr>
          </ng-template>
          <ng-template pTemplate="emptymessage"><tr><td colspan="8" class="empty-cell">Aucun compte administrateur.</td></tr></ng-template>
        </p-table>
      </section>
    } @else {
      <section class="panel empty-state">
        <i class="pi pi-lock"></i>
        <div>
          <strong>Gestion réservée au SUPER_ADMIN</strong>
          <p class="page-sub" style="margin:4px 0 0">Votre rôle permet de consulter les transactions et la configuration, mais pas de gérer les comptes administrateurs.</p>
        </div>
      </section>
    }

    <p-dialog [visible]="createVisible()" (visibleChange)="createVisible.set($event)" [modal]="true"
      [style]="{width:'min(560px,95vw)'}" header="Nouveau compte administrateur">
      <div class="form-stack">
        <div class="field"><label for="u-email">E-mail</label><input id="u-email" pInputText type="email" [(ngModel)]="newEmail" /></div>
        <div class="field"><label for="u-name">Nom complet</label><input id="u-name" pInputText [(ngModel)]="newFullName" /></div>
        <div class="field"><label for="u-pass">Mot de passe initial (12 caractères min.)</label>
          <input id="u-pass" pInputText type="password" [(ngModel)]="newPassword" autocomplete="new-password" /></div>
        <div class="field"><label>Rôles</label>
          <p-multiSelect [options]="allRoles" [(ngModel)]="newRoles" display="chip" styleClass="w" /></div>
      </div>
      <div class="dialog-actions">
        <p-button label="Annuler" severity="secondary" [text]="true" (onClick)="createVisible.set(false)" />
        <p-button label="Créer le compte" icon="pi pi-check" [loading]="busy()" [disabled]="!canCreate()" (onClick)="create()" />
      </div>
    </p-dialog>

    <p-dialog [visible]="!!actionUser() && !!actionType()" (visibleChange)="closeAction($event)" [modal]="true"
      [style]="{width:'min(560px,95vw)'}" [header]="actionTitle()">
      @if (actionUser(); as u) {
        <p class="page-sub" style="margin:0 0 12px"><strong class="mono">{{ u.email }}</strong> — {{ u.fullName }}</p>
        <div class="form-stack">
          @if (actionType() === 'ROLES') {
            <div class="field"><label>Rôles</label>
              <p-multiSelect [options]="allRoles" [(ngModel)]="editRoles" display="chip" styleClass="w" /></div>
          }
          @if (actionType() === 'RESET_PASSWORD') {
            <div class="field"><label for="u-newpass">Nouveau mot de passe (12 caractères min.)</label>
              <input id="u-newpass" pInputText type="password" [(ngModel)]="editPassword" autocomplete="new-password" /></div>
          }
          <div class="field"><label for="u-reason">Motif obligatoire (500 max.)</label>
            <textarea id="u-reason" pInputTextarea rows="3" maxlength="500" [(ngModel)]="actionReason"></textarea></div>
        </div>
        <div class="dialog-actions">
          <p-button label="Annuler" severity="secondary" [text]="true" (onClick)="closeAction(false)" />
          <p-button label="Confirmer" icon="pi pi-check" [loading]="busy()" [disabled]="!canSubmitAction()" (onClick)="submitAction()" />
        </div>
      }
    </p-dialog>
  </div>`,
  styles: [`
  .email { color: var(--text); font-weight: 500; }
  .lock-note { margin-top: 4px; font-size: 10.5px; color: var(--text-muted); }
  .cell-actions { display: inline-flex; gap: 2px; justify-content: flex-end; flex-wrap: wrap; }
  .form-stack { display: flex; flex-direction: column; gap: 12px; }
  .dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 16px; }
  .empty-cell { text-align: center; color: var(--text-muted); padding: 24px !important; }
  .empty-state { display: flex; align-items: flex-start; gap: 12px; color: var(--text-secondary); font-size: 13px; }
  .empty-state i { color: var(--text-muted); margin-top: 2px; }
  `]
})
export class UsersComponent implements OnInit {
  private api = inject(AdminApiService);
  private auth = inject(AuthService);
  private notif = inject(NotificationService);

  allRoles = ALL_ROLES;
  page = signal<AdminPage<AdminUserResponse> | null>(null);
  pageIndex = signal(0);
  loading = signal(true);
  busy = signal(false);

  canManage = computed(() => this.auth.can('users.manage'));
  activeRolesLabel = computed(() => (this.auth.user()?.roles ?? []).map(roleLabel).join(', ') || '—');

  createVisible = signal(false);
  newEmail = '';
  newFullName = '';
  newPassword = '';
  newRoles: Role[] = [];

  actionUser = signal<AdminUserResponse | null>(null);
  actionType = signal<UserAction | null>(null);
  editRoles: Role[] = [];
  editPassword = '';
  actionReason = '';

  ngOnInit(): void {
    if (this.canManage()) this.load(0);
    else this.loading.set(false);
  }

  label(role: string): string {
    return roleLabel(role);
  }

  private load(page: number): void {
    this.loading.set(true);
    this.api.listAdminUsers(page).subscribe({
      next: res => {
        this.page.set(res);
        this.pageIndex.set(res.page);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  onLazy(event: TableLazyLoadEvent): void {
    const rows = event.rows ?? 20;
    this.load(Math.floor((event.first ?? 0) / rows));
  }

  openCreate(): void {
    if (!this.canManage()) return;
    this.newEmail = '';
    this.newFullName = '';
    this.newPassword = '';
    this.newRoles = [];
    this.createVisible.set(true);
  }

  canCreate(): boolean {
    return this.canManage() &&
      this.newEmail.trim().length > 3 &&
      this.newFullName.trim().length > 0 &&
      this.newPassword.length >= 12 &&
      this.newRoles.length > 0;
  }

  create(): void {
    if (!this.canCreate()) return;
    this.busy.set(true);
    this.api.createAdminUser({
      email: this.newEmail.trim(),
      fullName: this.newFullName.trim(),
      initialPassword: this.newPassword,
      roles: [...this.newRoles]
    }).subscribe({
      next: u => {
        this.busy.set(false);
        this.createVisible.set(false);
        this.notif.success(`Compte ${u.email} créé.`);
        this.load(this.pageIndex());
      },
      error: () => this.busy.set(false)
    });
  }

  openAction(u: AdminUserResponse, type: UserAction): void {
    if (!this.canManage()) return;
    if (type === 'SUSPEND' && this.isSelf(u)) {
      this.notif.warn('Vous ne pouvez pas suspendre votre propre compte.');
      return;
    }
    this.actionUser.set(u);
    this.actionType.set(type);
    this.actionReason = '';
    this.editRoles = [...u.roles];
    this.editPassword = '';
  }

  closeAction(visible: boolean): void {
    if (!visible) {
      this.actionUser.set(null);
      this.actionType.set(null);
    }
  }

  actionTitle(): string {
    switch (this.actionType()) {
      case 'ROLES': return 'Modifier les rôles';
      case 'SUSPEND': return 'Suspendre le compte';
      case 'REACTIVATE': return 'Réactiver le compte';
      case 'RESET_TOTP': return 'Réinitialiser le TOTP';
      case 'RESET_PASSWORD': return 'Réinitialiser le mot de passe';
      default: return 'Action';
    }
  }

  canSubmitAction(): boolean {
    if (!this.canManage() || this.actionReason.trim().length === 0) return false;
    if (this.actionType() === 'ROLES') return this.editRoles.length > 0;
    if (this.actionType() === 'RESET_PASSWORD') return this.editPassword.length >= 12;
    return true;
  }

  submitAction(): void {
    const u = this.actionUser();
    const type = this.actionType();
    const reason = this.actionReason.trim();
    if (!u || !type || !this.canSubmitAction()) return;

    this.busy.set(true);
    const done = (label: string) => {
      this.busy.set(false);
      this.closeAction(false);
      this.notif.success(`${label} : ${u.email}.`);
      if (u.id === this.auth.user()?.id && type === 'ROLES') {
        this.auth.loadProfile().subscribe();
      }
      this.load(this.pageIndex());
    };
    const fail = () => this.busy.set(false);

    if (type === 'ROLES') {
      this.api.changeAdminRoles(u.id, [...this.editRoles], reason).subscribe({ next: () => done('Rôles mis à jour'), error: fail });
    } else if (type === 'SUSPEND') {
      this.api.suspendAdminUser(u.id, reason).subscribe({ next: () => done('Compte suspendu'), error: fail });
    } else if (type === 'REACTIVATE') {
      this.api.reactivateAdminUser(u.id, reason).subscribe({ next: () => done('Compte réactivé'), error: fail });
    } else if (type === 'RESET_TOTP') {
      this.api.resetAdminTotp(u.id, reason).subscribe({ next: () => done('TOTP réinitialisé'), error: fail });
    } else {
      this.api.resetAdminPassword(u.id, this.editPassword, reason).subscribe({ next: () => done('Mot de passe réinitialisé'), error: fail });
    }
  }

  private isSelf(u: AdminUserResponse): boolean {
    return u.id === this.auth.user()?.id;
  }
}
