import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { LedgerEntry } from '../../core/models';
import { KpiCardComponent } from '../../shared/components/kpi-card.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

@Component({
  selector: 'app-ledger', standalone: true, imports: [DatePipe, TableModule, KpiCardComponent, FcfaPipe, UsdtPipe],
  template: `
  <h1>Grand livre</h1><p class="sub">Écritures en partie double, immuables. Une correction passe par une écriture de contrepassation.</p>
  <div class="banner warn">Le sens débit/crédit de chaque compte doit être validé par la comptabilité avant la production.</div>
  <div class="grid g4">
    <app-kpi-card label="XOF · total débits" [value]="tot('XOF','DEBIT') | fcfa" />
    <app-kpi-card label="XOF · total crédits" [value]="tot('XOF','CREDIT') | fcfa" [alert]="tot('XOF','DEBIT') !== tot('XOF','CREDIT')" [hint]="balanced('XOF') ? 'Équilibré' : 'Déséquilibre'" />
    <app-kpi-card label="USDT · total débits" [value]="tot('USDT','DEBIT') | usdt" />
    <app-kpi-card label="USDT · total crédits" [value]="tot('USDT','CREDIT') | usdt" [alert]="!balanced('USDT')" [hint]="balanced('USDT') ? 'Équilibré' : 'Déséquilibre'" />
  </div>
  <div class="panel" style="margin-top:16px">
    <p-table [value]="rows()" [paginator]="true" [rows]="15" sortField="at" [sortOrder]="-1">
      <ng-template pTemplate="header"><tr><th pSortableColumn="at">Date</th><th>Transaction</th><th pSortableColumn="account">Compte</th><th>Sens</th><th class="right">Montant</th></tr></ng-template>
      <ng-template pTemplate="body" let-e><tr><td>{{ e.at | date:'dd/MM/yy HH:mm' }}</td><td class="mono">{{ e.txReference }}</td><td class="mono">{{ e.account }}</td><td>{{ e.side }}</td>
        <td class="right mono">{{ e.currency === 'XOF' ? (e.amount | fcfa) : (e.amount | usdt) }}</td></tr></ng-template>
      <ng-template pTemplate="emptymessage"><tr><td colspan="5">Aucune écriture comptable.</td></tr></ng-template>
    </p-table></div>`
})
export class LedgerComponent implements OnInit {
  private api = inject(AdminApiService);
  rows = signal<LedgerEntry[]>([]);
  private sums = computed(() => {
    const m: Record<string, number> = {};
    this.rows().forEach(e => { const k = e.currency + e.side; m[k] = (m[k] ?? 0) + e.amount; });
    return m;
  });
  tot = (c: 'XOF' | 'USDT', s: 'DEBIT' | 'CREDIT'): number => this.sums()[c + s] ?? 0;
  balanced = (c: 'XOF' | 'USDT'): boolean => Math.abs(this.tot(c, 'DEBIT') - this.tot(c, 'CREDIT')) < 1e-4;
  ngOnInit(): void { this.api.ledger().subscribe(r => this.rows.set(r)); }
}
