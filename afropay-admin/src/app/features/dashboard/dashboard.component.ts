import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import {
  DashboardSummary, ExchangeRateResponse, ProviderBalances, VolumeSeries, WindowTotals
} from '../../core/models';
import { KpiCardComponent } from '../../shared/components/kpi-card.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

@Component({
  selector: 'app-dashboard', standalone: true,
  imports: [DatePipe, RouterLink, TableModule, KpiCardComponent, StatusBadgeComponent, FcfaPipe, UsdtPipe],
  template: `
  <div class="page">
    <div class="page-header">
      <div>
        <span class="eyebrow">Supervision</span>
        <h1 class="page-title">Tableau de bord</h1>
        <p class="page-sub">Soldes fournisseurs, volumes et santé des dépendances. Les montants FCFA et USDT sont suivis séparément.</p>
      </div>
      @if (summary(); as s) {
        <div class="header-actions">
          <span class="snapshot">Snapshot {{ s.asOf | date:'dd/MM/yy HH:mm:ss' }}</span>
        </div>
      }
    </div>

    @if (summary(); as s) {
      @if (s.manualReviewCount > 0) {
        <div class="banner warn">
          <i class="pi pi-exclamation-triangle"></i>
          <span><strong>{{ s.manualReviewCount }} transaction(s)</strong> en revue manuelle nécessitent une vérification.
            <a routerLink="/transactions">Ouvrir la liste</a></span>
        </div>
      }
      @if (s.pendingRefundCount > 0) {
        <div class="banner warn">
          <i class="pi pi-replay"></i>
          <span><strong>{{ s.pendingRefundCount }} remboursement(s)</strong> exécuté(s) en attente de preuve via les transactions.</span>
        </div>
      }
      @if (s.health.criticalLiquidityAlert) {
        <div class="banner bad">
          <i class="pi pi-shield"></i>
          <span><strong>Alerte critique de liquidité :</strong> un seuil de sécurité fournisseur est franchi.</span>
        </div>
      }

      <div class="kpi-grid">
        <app-kpi-card label="Santé CoinPayments" [value]="s.health.coinPayments" [alert]="s.health.coinPayments === 'UNAVAILABLE'" />
        <app-kpi-card label="Santé PayDunya" [value]="s.health.payDunya" [alert]="s.health.payDunya === 'UNAVAILABLE'" />
        <app-kpi-card label="Fraîcheur du taux" [value]="s.health.exchangeRate.freshness"
          [alert]="s.health.exchangeRate.freshness !== 'FRESH'"
          [hint]="s.health.exchangeRate.fetchedAt ? ('Observé le ' + (s.health.exchangeRate.fetchedAt | date:'dd/MM/yy HH:mm')) : 'Aucun taux observé'" />
        <app-kpi-card label="Taux USDT/XOF actif" [value]="(rate()?.rate ?? 0).toFixed(2)"
          [hint]="rate()?.effectiveFrom ? ('Effectif le ' + (rate()?.effectiveFrom | date:'dd/MM/yy HH:mm')) : 'Taux public indisponible'" />
        <app-kpi-card label="Revue manuelle" [value]="'' + s.manualReviewCount" [alert]="s.manualReviewCount > 0" />
        <app-kpi-card label="Remboursements à exécuter" [value]="'' + s.pendingRefundCount" [alert]="s.pendingRefundCount > 0" />
        <app-kpi-card label="Alerte liquidité" [value]="s.health.criticalLiquidityAlert ? 'CRITIQUE' : 'NORMALE'"
          [alert]="s.health.criticalLiquidityAlert" hint="Seuils fournisseurs et engagements ouverts" />
        <app-kpi-card label="Dernier calcul" [value]="(s.asOf | date:'dd/MM/yy HH:mm') ?? ''" hint="Horodatage du snapshot serveur" />
      </div>

      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">Volumes par fenêtre</div>
            <div class="panel-sub">Transactions COMPLETED uniquement, hors remboursements.</div>
          </div>
          <div class="window-switch" role="tablist" aria-label="Fenêtre de période">
            @for (w of s.windows; track w.window) {
              <button type="button" class="wbtn" [class.on]="selectedWindow() === w.window" (click)="selectedWindow.set(w.window)">
                {{ w.window }}
              </button>
            }
          </div>
        </div>
        @if (activeWindow(); as w) {
          <div class="kpi-grid kpi-grid-3">
            <app-kpi-card label="Encaissé FCFA" [value]="(w.totalCollectedXof | fcfa)" />
            <app-kpi-card label="Versé FCFA" [value]="(w.totalPaidOutXof | fcfa)" />
            <app-kpi-card label="Commission FCFA" [value]="(w.commissionXof | fcfa)" hint="Transactions COMPLETED uniquement" />
            <app-kpi-card label="Encaissé USDT" [value]="(w.totalCollectedUsdt | usdt:2)" />
            <app-kpi-card label="Versé USDT" [value]="(w.totalPaidOutUsdt | usdt:2)" />
            <app-kpi-card label="Commission USDT" [value]="(w.commissionUsdt | usdt)" hint="Transactions COMPLETED uniquement" />
          </div>
        } @else {
          <p class="page-sub" style="margin:0">Aucune fenêtre de période disponible.</p>
        }
      </section>
    } @else {
      <div class="panel loading-panel"><i class="pi pi-spin pi-spinner"></i> Chargement du résumé…</div>
    }

    <section class="panel">
      <div class="panel-head">
        <div>
          <div class="panel-title">Volumes journaliers</div>
          <div class="panel-sub">30 derniers jours · séries agrégées par journée</div>
        </div>
      </div>
      <p-table [value]="volumes()?.points ?? []" [loading]="loadingVolumes()" [scrollable]="true"
        scrollHeight="330px" styleClass="p-datatable-sm">
        <ng-template pTemplate="header"><tr>
          <th>Jour</th><th class="right">Collecté FCFA</th><th class="right">Versé FCFA</th>
          <th class="right">Collecté USDT</th><th class="right">Versé USDT</th>
          <th class="right">Commission FCFA</th><th class="right">Commission USDT</th>
        </tr></ng-template>
        <ng-template pTemplate="body" let-p>
          <tr>
            <td class="mono nowrap">{{ p.day }}</td>
            <td class="right num">{{ p.collectedXof | fcfa }}</td>
            <td class="right num">{{ p.paidOutXof | fcfa }}</td>
            <td class="right num">{{ p.collectedUsdt | usdt:2 }}</td>
            <td class="right num">{{ p.paidOutUsdt | usdt:2 }}</td>
            <td class="right num">{{ p.commissionXof | fcfa }}</td>
            <td class="right num">{{ p.commissionUsdt | usdt }}</td>
          </tr>
        </ng-template>
        <ng-template pTemplate="emptymessage"><tr><td colspan="7" class="empty-cell">Aucune donnée de volume sur la période.</td></tr></ng-template>
      </p-table>
    </section>

    @if (balances(); as b) {
      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">Soldes fournisseurs & liquidité</div>
            <div class="panel-sub">Calculé le {{ b.asOf | date:'dd/MM/yy HH:mm:ss' }} · les devises ne sont jamais additionnées.</div>
          </div>
          <span class="status" [class]="'status ' + (b.criticalAlert ? 'critical' : 'ok')">
            {{ b.criticalAlert ? 'Alerte critique' : 'Situation normale' }}
          </span>
        </div>

        <div class="provider-grid">
          <div class="provider-box">
            <span class="provider-name">CoinPayments</span>
            <app-status-badge [status]="b.coinPayments.state" />
            @if (b.coinPayments.message) { <span class="provider-msg">{{ b.coinPayments.message }}</span> }
          </div>
          <div class="provider-box">
            <span class="provider-name">PayDunya</span>
            <app-status-badge [status]="b.payDunya.state" />
            @if (b.payDunya.message) { <span class="provider-msg">{{ b.payDunya.message }}</span> }
          </div>
        </div>

        <div class="liquidity-grid">
          <div class="liquidity-card">
            <div class="row-between">
              <h3>Liquidité USDT globale</h3>
              <app-status-badge [status]="b.usdtGlobal.status" />
            </div>
            <dl class="kv compact">
              <dt>Solde disponible</dt><dd class="num">{{ b.usdtGlobal.balance | usdt:2 }}</dd>
              <dt>Engagements</dt><dd class="num">{{ b.usdtGlobal.commitments | usdt:2 }}</dd>
              <dt>Seuil de sécurité</dt><dd class="num">{{ b.usdtGlobal.safetyThreshold | usdt:2 }}</dd>
              <dt>Excédent / manque</dt><dd class="num">{{ b.usdtGlobal.headroom | usdt:2 }} / {{ b.usdtGlobal.shortfall | usdt:2 }}</dd>
            </dl>
          </div>
          <div class="liquidity-card">
            <div class="row-between">
              <h3>Liquidité FCFA</h3>
              <app-status-badge [status]="b.xof.status" />
            </div>
            <dl class="kv compact">
              <dt>Solde disponible</dt><dd class="num">{{ b.xof.balance | fcfa }}</dd>
              <dt>Engagements</dt><dd class="num">{{ b.xof.commitments | fcfa }}</dd>
              <dt>Seuil de sécurité</dt><dd class="num">{{ b.xof.safetyThreshold | fcfa }}</dd>
              <dt>Excédent / manque</dt><dd class="num">{{ b.xof.headroom | fcfa }} / {{ b.xof.shortfall | fcfa }}</dd>
            </dl>
          </div>
        </div>

        @if (b.usdtNetworks.length) {
          <div style="margin-top:16px">
            <div class="section-kicker" style="margin-bottom:8px">Liquidité par réseau USDT</div>
            <p-table [value]="b.usdtNetworks" styleClass="p-datatable-sm">
              <ng-template pTemplate="header"><tr>
                <th>Réseau</th><th>Statut</th><th class="right">Solde</th>
                <th class="right">Engagements</th><th class="right">Seuil</th>
              </tr></ng-template>
              <ng-template pTemplate="body" let-n>
                <tr>
                  <td class="mono">{{ n.network }}</td>
                  <td><app-status-badge [status]="n.liquidity.status" /></td>
                  <td class="right num">{{ n.liquidity.balance | usdt:2 }}</td>
                  <td class="right num">{{ n.liquidity.commitments | usdt:2 }}</td>
                  <td class="right num">{{ n.liquidity.safetyThreshold | usdt:2 }}</td>
                </tr>
              </ng-template>
            </p-table>
          </div>
        }
      </section>
    }

    @if (summary(); as s) {
      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">Transactions par statut</div>
            <div class="panel-sub">Répartition des transactions actives sur l'ensemble des flux.</div>
          </div>
        </div>
        <div class="status-bars">
          @for (st of byStatus(); track st[0]) {
            <div class="status-bar">
              <span class="mono">{{ st[0] }}</span>
              <div class="track"><div class="fill" [style.width.%]="st[1] / maxStatus() * 100"></div></div>
              <b class="count">{{ st[1] }}</b>
            </div>
          } @empty {
            <p class="page-sub" style="margin:0">Aucune transaction.</p>
          }
        </div>
      </section>
    }
  </div>`,
  styles: [`
  .snapshot { color: var(--text-muted); font-size: 11.5px; font-variant-numeric: tabular-nums; padding: 4px 9px; border: 1px solid var(--border); border-radius: 999px; background: var(--surface); }
  .window-switch { display: inline-flex; padding: 2px; gap: 2px; background: var(--surface-subtle); border: 1px solid var(--border); border-radius: 8px; }
  .wbtn { border: 0; background: transparent; border-radius: 6px; padding: 5px 10px; color: var(--text-muted); font-size: 11.5px; font-weight: 600; cursor: pointer; }
  .wbtn:hover { color: var(--text); }
  .wbtn.on { background: var(--surface); color: var(--brand); box-shadow: var(--shadow-xs); }
  .loading-panel { display: flex; align-items: center; gap: 8px; color: var(--text-muted); font-size: 13px; }
  .empty-cell { text-align: center; color: var(--text-muted); padding: 22px !important; }
  .provider-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; margin-bottom: 14px; }
  .provider-box { display: flex; align-items: center; gap: 9px; padding: 11px 12px; border: 1px solid var(--border); border-radius: var(--radius); background: var(--surface-subtle); flex-wrap: wrap; }
  .provider-name { font-size: 12.5px; font-weight: 650; color: var(--text); }
  .provider-msg { color: var(--text-muted); font-size: 11.5px; }
  .liquidity-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
  .liquidity-card { border: 1px solid var(--border); border-radius: var(--radius); padding: 14px; background: var(--surface); }
  .liquidity-card h3 { font-size: 12.5px; font-weight: 650; margin-bottom: 10px; }
  @media (max-width: 760px) {
    .provider-grid, .liquidity-grid { grid-template-columns: 1fr; }
    .status-bar { grid-template-columns: 160px minmax(60px, 1fr) 36px; }
  }
  `]
})
export class DashboardComponent implements OnInit {
  private api = inject(AdminApiService);

  summary = signal<DashboardSummary | null>(null);
  volumes = signal<VolumeSeries | null>(null);
  balances = signal<ProviderBalances | null>(null);
  rate = signal<ExchangeRateResponse | null>(null);
  loadingVolumes = signal(true);
  selectedWindow = signal('7d');

  activeWindow = computed<WindowTotals | null>(() => {
    const s = this.summary();
    if (!s) return null;
    return s.windows.find(w => w.window === this.selectedWindow()) ?? s.windows[0] ?? null;
  });

  byStatus = computed<[string, number][]>(() => {
    const counts = this.summary()?.countsByStatus ?? {};
    return Object.entries(counts)
      .map(([k, v]) => [k, Number(v)] as [string, number])
      .filter(([, n]) => n > 0)
      .sort((a, b) => b[1] - a[1]);
  });

  maxStatus = computed(() => Math.max(1, ...this.byStatus().map(s => s[1])));

  ngOnInit(): void {
    this.api.dashboardSummary().subscribe({
      next: s => {
        this.summary.set(s);
        if (!s.windows.some(w => w.window === this.selectedWindow())) {
          this.selectedWindow.set(s.windows[0]?.window ?? '7d');
        }
      }
    });
    this.api.dashboardVolumes().subscribe({
      next: v => { this.volumes.set(v); this.loadingVolumes.set(false); },
      error: () => this.loadingVolumes.set(false)
    });
    this.api.dashboardBalances().subscribe({ next: b => this.balances.set(b) });
    this.api.currentExchangeRate('USDT', 'XOF').subscribe({ next: r => this.rate.set(r) });
  }
}
