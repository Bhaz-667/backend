import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import {
  Direction, Operator, TransactionSearchFilters, TransactionSummary, TX_STATUSES, TxStatus
} from '../../core/models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

@Component({
  selector: 'app-transactions', standalone: true,
  imports: [
    DatePipe, FormsModule, RouterLink, TableModule, ButtonModule, DropdownModule,
    InputTextModule, StatusBadgeComponent, FcfaPipe, UsdtPipe
  ],
  template: `
  <div class="page">
    <div class="page-header">
      <div>
        <span class="eyebrow">Opérations</span>
        <h1 class="page-title">Transactions</h1>
        <p class="page-sub">Recherche paginée côté serveur, triées des plus récentes aux plus anciennes. Les numéros sont masqués dans la liste.</p>
      </div>
      <div class="header-actions">
        <span class="result-count">{{ total() }} résultat{{ total() > 1 ? 's' : '' }}</span>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <div class="panel-title">Filtres de recherche</div>
          <div class="panel-sub">Référence exacte et téléphone au format E.164 sans espace (ex. +22890123456).</div>
        </div>
      </div>
      <div class="filter-grid">
        <div class="field">
          <label for="f-ref">Référence exacte</label>
          <input id="f-ref" pInputText class="mono" [(ngModel)]="filters.reference" placeholder="KAL-XXXXXXXX" (keyup.enter)="search()" />
        </div>
        <div class="field">
          <label for="f-status">Statut</label>
          <p-dropdown inputId="f-status" [options]="statuses" [(ngModel)]="filters.status" [showClear]="true" placeholder="Tous" />
        </div>
        <div class="field">
          <label for="f-phone">Téléphone (E.164)</label>
          <input id="f-phone" pInputText class="mono" [(ngModel)]="filters.phone" placeholder="+22890123456" (keyup.enter)="search()" />
        </div>
        <div class="field">
          <label for="f-dir">Sens</label>
          <p-dropdown inputId="f-dir" [options]="dirs" [(ngModel)]="filters.direction" [showClear]="true" optionLabel="l" optionValue="v" placeholder="Tous" />
        </div>
        <div class="field">
          <label for="f-network">Réseau</label>
          <p-dropdown inputId="f-network" [options]="networks" [(ngModel)]="filters.cryptoNetworkCode" [showClear]="true" placeholder="Tous" />
        </div>
        <div class="field">
          <label for="f-operator">Opérateur</label>
          <p-dropdown inputId="f-operator" [options]="operators" [(ngModel)]="filters.operator" [showClear]="true" placeholder="Tous" />
        </div>
        <div class="field">
          <label for="f-hash">Hash on-chain</label>
          <input id="f-hash" pInputText class="mono" maxlength="100" [(ngModel)]="filters.txHash" placeholder="0x… / hash TRON" (keyup.enter)="search()" />
        </div>
        <div class="field">
          <label for="f-provider">Référence fournisseur</label>
          <input id="f-provider" pInputText class="mono" maxlength="100" [(ngModel)]="filters.providerReference" placeholder="Réf. payout" (keyup.enter)="search()" />
        </div>
        <div class="field">
          <label for="f-from">Du</label>
          <input id="f-from" pInputText type="datetime-local" [(ngModel)]="filters.from" />
        </div>
        <div class="field">
          <label for="f-to">Au</label>
          <input id="f-to" pInputText type="datetime-local" [(ngModel)]="filters.to" />
        </div>
      </div>
      <div class="filter-footer">
        <span class="filter-note">Champs vides ignorés · période convertie en UTC pour l'API.</span>
        <div class="filter-actions">
          <p-button label="Réinitialiser" severity="secondary" [outlined]="true" (onClick)="reset()" />
          <p-button label="Rechercher" icon="pi pi-search" [loading]="loading()" (onClick)="search()" />
        </div>
      </div>
    </section>

    <section class="panel flush">
      <p-table [value]="rows()" [lazy]="true" [paginator]="true" [rows]="size()" [first]="first()"
        [totalRecords]="total()" (onLazyLoad)="onLazyLoad($event)" [loading]="loading()"
        [rowHover]="true" dataKey="reference">
        <ng-template pTemplate="header"><tr>
          <th>Référence</th><th>Sens</th><th>Statut</th>
          <th class="right">Montant FCFA</th><th class="right">Montant USDT</th>
          <th>Téléphone</th><th>Remboursement</th><th>Créée le</th><th class="right">Action</th>
        </tr></ng-template>
        <ng-template pTemplate="body" let-t>
          <tr>
            <td>
              <span class="mono ref">{{ t.reference }}</span>
              @if (t.manualReview) { <span class="status warn" style="margin-left:6px">REVUE</span> }
            </td>
            <td class="nowrap">{{ t.direction === 'CRYPTO_TO_MOBILE_MONEY' ? 'Crypto → Mobile Money' : 'Mobile Money → Crypto' }}</td>
            <td><app-status-badge [status]="t.status" /></td>
            <td class="right num">{{ t.amountFcfa | fcfa }}</td>
            <td class="right num">{{ t.amountUsdt | usdt:2 }}</td>
            <td class="mono">{{ t.maskedPhone ?? '—' }}</td>
            <td>
              @if (t.refundState && t.refundState !== 'NOT_APPLICABLE') {
                <app-status-badge [status]="t.refundState" />
              } @else { <span class="faint">—</span> }
            </td>
            <td class="nowrap num">{{ t.createdAt | date:'dd/MM/yy HH:mm' }}</td>
            <td class="right">
              <a class="link-inline" [routerLink]="['/transactions', t.reference]">
                Détail <i class="pi pi-arrow-up-right" style="font-size:10px"></i>
              </a>
            </td>
          </tr>
        </ng-template>
        <ng-template pTemplate="emptymessage"><tr><td colspan="9" class="empty-cell">Aucune transaction ne correspond à ces filtres.</td></tr></ng-template>
      </p-table>
    </section>
  </div>`,
  styles: [`
  .result-count { color: var(--text-muted); font-size: 12px; font-variant-numeric: tabular-nums; padding: 4px 9px; border: 1px solid var(--border); border-radius: 999px; background: var(--surface); }
  .filter-footer { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--border); }
  .filter-note { color: var(--text-muted); font-size: 11.5px; }
  .empty-cell { text-align: center; color: var(--text-muted); padding: 26px !important; }
  .ref { color: var(--text); font-weight: 500; }
  `]
})
export class TransactionsComponent implements OnInit {
  private api = inject(AdminApiService);

  rows = signal<TransactionSummary[]>([]);
  total = signal(0);
  page = signal(0);
  size = signal(20);
  loading = signal(true);
  first = computed(() => this.page() * this.size());

  statuses = TX_STATUSES;
  networks = ['USDT_TRC20', 'USDT_BEP20'];
  operators: Operator[] = ['MIXX_BY_YAS', 'MOOV_AFRICA', 'MTN_MOMO', 'ORANGE_MONEY', 'WAVE'];
  dirs: { l: string; v: Direction }[] = [
    { l: 'Crypto → Mobile Money', v: 'CRYPTO_TO_MOBILE_MONEY' },
    { l: 'Mobile Money → Crypto', v: 'MOBILE_MONEY_TO_CRYPTO' }
  ];

  filters: {
    reference: string; status: TxStatus | null; phone: string;
    direction: Direction | null; cryptoNetworkCode: string | null; operator: Operator | null;
    txHash: string; providerReference: string; from: string; to: string;
  } = {
    reference: '', status: null, phone: '', direction: null, cryptoNetworkCode: null, operator: null,
    txHash: '', providerReference: '', from: '', to: ''
  };

  ngOnInit(): void {
    this.load(0, this.size());
  }

  search(): void {
    this.load(0, this.size());
  }

  reset(): void {
    this.filters = {
      reference: '', status: null, phone: '', direction: null, cryptoNetworkCode: null, operator: null,
      txHash: '', providerReference: '', from: '', to: ''
    };
    this.load(0, this.size());
  }

  private toIso(value: string): string | undefined {
    if (!value) return undefined;
    const d = new Date(value);
    return Number.isNaN(d.getTime()) ? undefined : d.toISOString();
  }

  onLazyLoad(event: TableLazyLoadEvent): void {
    const rows = event.rows ?? this.size();
    const first = event.first ?? 0;
    this.load(Math.floor(first / rows), rows);
  }

  private load(page: number, size: number): void {
    this.loading.set(true);
    const query: TransactionSearchFilters = {
      reference: this.filters.reference || undefined,
      status: this.filters.status ?? undefined,
      phone: this.filters.phone || undefined,
      direction: this.filters.direction ?? undefined,
      cryptoNetworkCode: this.filters.cryptoNetworkCode ?? undefined,
      operator: this.filters.operator ?? undefined,
      txHash: this.filters.txHash || undefined,
      providerReference: this.filters.providerReference || undefined,
      from: this.toIso(this.filters.from),
      to: this.toIso(this.filters.to)
    };
    this.api.searchTransactions(query, page, size).subscribe({
      next: res => {
        this.rows.set(res.content);
        this.page.set(res.page);
        this.size.set(res.size);
        this.total.set(res.totalElements);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }
}
