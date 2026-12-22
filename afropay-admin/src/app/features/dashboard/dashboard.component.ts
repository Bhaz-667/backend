import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AdminApiService } from '../../core/services/admin-api.service';
import { RateEntry, Refund, Transaction } from '../../core/models';
import { KpiCardComponent } from '../../shared/components/kpi-card.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

@Component({
  selector: 'app-dashboard', standalone: true, imports: [KpiCardComponent, FcfaPipe, UsdtPipe, RouterLink],
  template: `
  <h1>Supervision</h1><p class="sub">Les montants FCFA et USDT sont toujours présentés séparément.</p>
  @if (manual() > 0) { <div class="banner warn"><strong>{{ manual() }} transaction(s)</strong> en revue manuelle. <a routerLink="/transactions">Ouvrir la liste</a></div> }
  @if (stale()) { <div class="banner bad">Le taux de change est périmé : les nouveaux devis sont bloqués.</div> }
  <div class="grid g4">
    <app-kpi-card label="Volume brut FCFA (terminées)" [value]="volFcfa() | fcfa" />
    <app-kpi-card label="Volume brut USDT (terminées)" [value]="volUsdt() | usdt:2" />
    <app-kpi-card label="Commissions encaissées FCFA" [value]="comFcfa() | fcfa" hint="Reconnue au statut COMPLETED" />
    <app-kpi-card label="Commissions encaissées USDT" [value]="comUsdt() | usdt" />
    <app-kpi-card label="Transactions en cours" [value]="'' + inProgress()" />
    <app-kpi-card label="Échecs / expirées" [value]="'' + failed()" [alert]="failed() > 0" />
    <app-kpi-card label="Remboursements à traiter" [value]="'' + refundsPending()" [alert]="refundsPending() > 0" />
    <app-kpi-card label="Taux USD/XOF actif" [value]="(rate()?.value ?? 0).toFixed(2)" [hint]="rate()?.type === 'MANUAL' ? 'Override manuel' : 'Frankfurter'" />
  </div>
  <div class="panel" style="margin-top:16px"><h3>Transactions par statut</h3>
    @for (s of byStatus(); track s[0]) {
      <div class="bar"><span class="mono n">{{ s[0] }}</span><div class="t"><div class="f" [style.width.%]="s[1] / max() * 100"></div></div><b class="mono">{{ s[1] }}</b></div>
    }
  </div>`,
  styles: [`.bar{display:grid;grid-template-columns:260px 1fr 30px;gap:10px;align-items:center;margin:6px 0}.n{font-size:12px}
  .t{background:#e2e8f0;border-radius:6px;height:10px}.f{background:var(--indigo);height:10px;border-radius:6px}a{color:var(--blue)}`]
})
export class DashboardComponent implements OnInit {
  private api = inject(AdminApiService);
  txs = signal<Transaction[]>([]); refunds = signal<Refund[]>([]); rate = signal<RateEntry | undefined>(undefined);
  private done = computed(() => this.txs().filter(t => t.status === 'COMPLETED'));
  volFcfa = computed(() => this.done().reduce((a, t) => a + t.grossFcfa, 0));
  volUsdt = computed(() => this.done().reduce((a, t) => a + t.grossUsdt, 0));
  comFcfa = computed(() => this.done().filter(t => t.direction === 'CRYPTO_TO_MOBILE_MONEY').reduce((a, t) => a + t.commissionFcfa, 0));
  comUsdt = computed(() => this.done().filter(t => t.direction === 'MOBILE_MONEY_TO_CRYPTO').reduce((a, t) => a + t.commissionUsdt, 0));
  manual = computed(() => this.txs().filter(t => t.manualReview).length);
  failed = computed(() => this.txs().filter(t => ['FAILED', 'EXPIRED'].includes(t.status)).length);
  inProgress = computed(() => this.txs().filter(t => !['COMPLETED', 'FAILED', 'EXPIRED', 'CANCELLED', 'REFUNDED'].includes(t.status)).length);
  refundsPending = computed(() => this.refunds().filter(r => ['REQUESTED', 'UNDER_REVIEW', 'APPROVED', 'PROCESSING'].includes(r.status)).length);
  stale = computed(() => { const r = this.rate(); return !!r && Date.now() - new Date(r.observedAt).getTime() > 5 * 86400000; });
  byStatus = computed(() => { const m = new Map<string, number>(); this.txs().forEach(t => m.set(t.status, (m.get(t.status) ?? 0) + 1)); return [...m.entries()].sort((a, b) => b[1] - a[1]); });
  max = computed(() => Math.max(1, ...this.byStatus().map(s => s[1])));

  ngOnInit(): void {
    forkJoin({ t: this.api.transactions(), r: this.api.refunds(), x: this.api.rates() }).subscribe(({ t, r, x }) => {
      this.txs.set(t); this.refunds.set(r); this.rate.set(x.find(e => e.active));
    });
  }
}
