import { Component, OnInit, inject, signal } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { MockCollection, MockPayout } from '../../core/models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';

@Component({
  selector: 'app-mobile-money-simulator', standalone: true,
  imports: [ButtonModule, TableModule, StatusBadgeComponent, FcfaPipe],
  template: `
  <div class="page">
    <div class="page-header">
      <div>
        <span class="eyebrow">Outils de test</span>
        <h1 class="page-title">Simulateur Mobile Money</h1>
        <p class="page-sub">Pilote les collections et payouts en attente. Nécessite le profil Spring <span class="mono">mock-mm</span> actif côté back-end.</p>
      </div>
      <div class="header-actions">
        <p-button label="Rafraîchir" icon="pi pi-refresh" [loading]="loading()" (onClick)="refresh()" />
      </div>
    </div>

    <div class="permission-note">
      <i class="pi pi-info-circle"></i>
      <span><strong>Mode test</strong> — outil désactivé en production, aucune donnée réelle n'est modifiée.</span>
    </div>

    @if (error()) {
      <div class="banner warn" role="alert">
        <i class="pi pi-exclamation-triangle"></i>
        <span>{{ error() }}</span>
      </div>
    }

    <section class="panel flush">
      <div class="panel-head">
        <div>
          <div class="panel-title">Collections en attente</div>
          <div class="panel-sub">{{ collections().length }} élément{{ collections().length > 1 ? 's' : '' }} retourné{{ collections().length > 1 ? 's' : '' }} par le simulateur.</div>
        </div>
        <span class="status neutral">{{ pendingCollections() }} en attente</span>
      </div>
      <p-table [value]="collections()" [loading]="loading()" styleClass="p-datatable-sm">
        <ng-template pTemplate="header"><tr>
          <th>Token</th><th>Référence</th><th class="right">Montant FCFA</th>
          <th>Téléphone</th><th>Opérateur</th><th>Statut</th><th class="right">Simulation</th>
        </tr></ng-template>
        <ng-template pTemplate="body" let-c>
          <tr>
            <td class="mono">{{ c.token }}</td>
            <td class="mono">{{ c.reference }}</td>
            <td class="right num">{{ c.amountFcfa | fcfa }}</td>
            <td class="mono">{{ c.payerPhoneNumber ?? '—' }}</td>
            <td class="mono">{{ c.operator ?? '—' }}</td>
            <td><app-status-badge [status]="c.status" /></td>
            <td class="right">
              <div class="cell-actions">
                <p-button label="Confirmer succès" size="small" severity="success"
                  [disabled]="c.status !== 'PENDING' || busyToken() === c.token"
                  (onClick)="confirmCollection(c, true)" />
                <p-button label="Confirmer échec" size="small" severity="danger" [outlined]="true"
                  [disabled]="c.status !== 'PENDING' || busyToken() === c.token"
                  (onClick)="confirmCollection(c, false)" />
              </div>
            </td>
          </tr>
        </ng-template>
        <ng-template pTemplate="emptymessage"><tr><td colspan="7" class="empty-cell">Aucune collection en attente.</td></tr></ng-template>
      </p-table>
    </section>

    <section class="panel flush">
      <div class="panel-head">
        <div>
          <div class="panel-title">Payouts en attente</div>
          <div class="panel-sub">{{ payouts().length }} élément{{ payouts().length > 1 ? 's' : '' }} retourné{{ payouts().length > 1 ? 's' : '' }} par le simulateur.</div>
        </div>
        <span class="status neutral">{{ pendingPayouts() }} en attente</span>
      </div>
      <p-table [value]="payouts()" [loading]="loading()" styleClass="p-datatable-sm">
        <ng-template pTemplate="header"><tr>
          <th>Token</th><th>Référence</th><th class="right">Montant FCFA</th>
          <th>Téléphone</th><th>Opérateur</th><th>Statut</th><th class="right">Simulation</th>
        </tr></ng-template>
        <ng-template pTemplate="body" let-p>
          <tr>
            <td class="mono">{{ p.token }}</td>
            <td class="mono">{{ p.reference }}</td>
            <td class="right num">{{ p.amountFcfa | fcfa }}</td>
            <td class="mono">{{ p.phoneNumber ?? '—' }}</td>
            <td class="mono">{{ p.operator ?? '—' }}</td>
            <td><app-status-badge [status]="p.status" /></td>
            <td class="right">
              <div class="cell-actions">
                <p-button label="Confirmer succès" size="small" severity="success"
                  [disabled]="!isPendingPayout(p) || busyToken() === p.token"
                  (onClick)="confirmPayout(p, true)" />
                <p-button label="Confirmer échec" size="small" severity="danger" [outlined]="true"
                  [disabled]="!isPendingPayout(p) || busyToken() === p.token"
                  (onClick)="confirmPayout(p, false)" />
              </div>
            </td>
          </tr>
        </ng-template>
        <ng-template pTemplate="emptymessage"><tr><td colspan="7" class="empty-cell">Aucun payout en attente.</td></tr></ng-template>
      </p-table>
    </section>
  </div>`,
  styles: [`
  .cell-actions { display: inline-flex; gap: 4px; justify-content: flex-end; flex-wrap: wrap; }
  .empty-cell { text-align: center; color: var(--text-muted); padding: 24px !important; }
  `]
})
export class MobileMoneySimulatorComponent implements OnInit {
  private api = inject(AdminApiService);
  private notif = inject(NotificationService);

  collections = signal<MockCollection[]>([]);
  payouts = signal<MockPayout[]>([]);
  loading = signal(true);
  busyToken = signal<string | null>(null);
  error = signal('');

  ngOnInit(): void {
    this.refresh();
  }

  pendingCollections(): number {
    return this.collections().filter(c => c.status === 'PENDING').length;
  }

  pendingPayouts(): number {
    return this.payouts().filter(p => this.isPendingPayout(p)).length;
  }

  isPendingPayout(p: MockPayout): boolean {
    return p.status === 'PENDING' || p.status === 'CREATED';
  }

  refresh(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.mockMobileMoneyState().subscribe({
      next: state => {
        this.collections.set(state.collections ?? []);
        this.payouts.set(state.payouts ?? []);
        this.loading.set(false);
      },
      error: (e: { error?: { message?: string }; message?: string }) => {
        this.loading.set(false);
        this.collections.set([]);
        this.payouts.set([]);
        this.error.set(
          e.error?.message ??
          "Simulateur indisponible : démarrez le back-end avec le profil Spring 'mock-mm'."
        );
      }
    });
  }

  confirmCollection(c: MockCollection, success: boolean): void {
    this.busyToken.set(c.token);
    this.api.confirmMockCollection(c.token, success).subscribe({
      next: () => {
        this.busyToken.set(null);
        this.notif.success(`Collection ${c.reference} ${success ? 'confirmée en succès' : 'confirmée en échec'}.`);
        this.refresh();
      },
      error: () => this.busyToken.set(null)
    });
  }

  confirmPayout(p: MockPayout, success: boolean): void {
    this.busyToken.set(p.token);
    this.api.confirmMockPayout(p.token, success).subscribe({
      next: () => {
        this.busyToken.set(null);
        this.notif.success(`Payout ${p.reference} ${success ? 'confirmé en succès' : 'confirmé en échec'}.`);
        this.refresh();
      },
      error: () => this.busyToken.set(null)
    });
  }
}
