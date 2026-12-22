import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Transaction } from '../../core/models';
import { checkInvariant } from '../../core/models/finance';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

@Component({
  selector: 'app-transactions', standalone: true,
  imports: [DatePipe, FormsModule, TableModule, ButtonModule, DialogModule, DropdownModule, InputTextModule, InputTextareaModule, TagModule, StatusBadgeComponent, FcfaPipe, UsdtPipe],
  template: `
  <h1>Transactions</h1><p class="sub">Recherche, suivi et revue manuelle des opérations.</p>
  <div class="panel row">
    <div class="field"><label>Référence / TXID / réf. fournisseur</label><input pInputText [(ngModel)]="q" placeholder="KAL-…" /></div>
    <div class="field"><label>Sens</label><p-dropdown [options]="dirs" [(ngModel)]="dir" [showClear]="true" placeholder="Tous" optionLabel="l" optionValue="v" /></div>
    <div class="field"><label>Statut</label><p-dropdown [options]="statuses()" [(ngModel)]="status" [showClear]="true" placeholder="Tous" /></div>
    <div class="field"><label>Réseau</label><p-dropdown [options]="['USDT_TRC20','USDT_BEP20']" [(ngModel)]="net" [showClear]="true" placeholder="Tous" /></div>
    <div class="field"><label>Revue manuelle</label><p-dropdown [options]="yn" [(ngModel)]="manual" optionLabel="l" optionValue="v" [showClear]="true" placeholder="Toutes" /></div>
  </div>
  <div class="panel">
    <p-table [value]="filtered()" [paginator]="true" [rows]="10" [loading]="loading()" [rowHover]="true" dataKey="id">
      <ng-template pTemplate="header"><tr><th>Référence</th><th>Sens</th><th>Statut</th><th class="right">Brut</th><th class="right">Net</th><th>Réseau</th><th>Créée le</th><th></th></tr></ng-template>
      <ng-template pTemplate="body" let-t>
        <tr>
          <td class="mono">{{ t.reference }} @if (t.manualReview) { <p-tag severity="warning" value="REVUE" /> }</td>
          <td>{{ t.direction === 'CRYPTO_TO_MOBILE_MONEY' ? 'Crypto → Momo' : 'Momo → Crypto' }}</td>
          <td><app-status-badge [status]="t.status" /></td>
          <td class="right mono">{{ t.direction === 'CRYPTO_TO_MOBILE_MONEY' ? (t.grossFcfa | fcfa) : (t.grossUsdt | usdt:2) }}</td>
          <td class="right mono">{{ t.direction === 'CRYPTO_TO_MOBILE_MONEY' ? (t.netFcfa | fcfa) : (t.netUsdt | usdt:2) }}</td>
          <td class="mono">{{ t.network }}</td><td>{{ t.createdAt | date:'dd/MM/yy HH:mm' }}</td>
          <td><p-button icon="pi pi-eye" [text]="true" label="Détail" (onClick)="open(t)" /></td>
        </tr>
      </ng-template>
      <ng-template pTemplate="emptymessage"><tr><td colspan="8">Aucune transaction ne correspond à ces filtres.</td></tr></ng-template>
    </p-table>
  </div>

  <p-dialog [visible]="!!sel()" (visibleChange)="sel.set(null)" [modal]="true" [style]="{width:'min(760px,95vw)'}" header="Détail de la transaction">
    @if (sel(); as t) {
      <dl class="kv">
        <dt>Référence</dt><dd class="mono">{{ t.reference }}</dd>
        <dt>Statut</dt><dd><app-status-badge [status]="t.status" /></dd>
        <dt>Sens</dt><dd>{{ t.direction }}</dd>
        <dt>Téléphone</dt><dd class="mono">{{ t.phoneMasked }} ({{ t.operator }})</dd>
        <dt>Taux figé</dt><dd class="mono">{{ t.rate }} XOF/USDT · observé le {{ t.rateObservedAt | date:'dd/MM/yy HH:mm' }}</dd>
        <dt>Brut</dt><dd class="mono">{{ t.grossFcfa | fcfa }} ≈ {{ t.grossUsdt | usdt }}</dd>
        @if (t.direction === 'CRYPTO_TO_MOBILE_MONEY') {
          <dt>Commission</dt><dd class="mono">{{ t.commissionFcfa | fcfa }}</dd><dt>Net à verser</dt><dd class="mono">{{ t.netFcfa | fcfa }}</dd>
          <dt>Adresse de dépôt</dt><dd class="mono">{{ t.depositAddress }}</dd>
        } @else {
          <dt>Commission</dt><dd class="mono">{{ t.commissionUsdt | usdt }}</dd><dt>Frais réseau</dt><dd class="mono">{{ t.networkFeeUsdt | usdt }}</dd>
          <dt>Net à transférer</dt><dd class="mono">{{ t.netUsdt | usdt }}</dd><dt>Adresse de réception</dt><dd class="mono">{{ t.receptionAddress }}</dd>
        }
        <dt>TXID</dt><dd class="mono">{{ t.txHash ?? '—' }}</dd><dt>Réf. fournisseur</dt><dd class="mono">{{ t.providerRef ?? '—' }}</dd>
        @if (t.failureReason) { <dt>Motif d’échec</dt><dd>{{ t.failureReason }}</dd> }
      </dl>
      <div class="banner" [class.ok]="invariant(t)" [class.bad]="!invariant(t)" style="margin-top:12px">
        Invariant brut = net + commission + frais : {{ invariant(t) ? 'respecté' : 'VIOLÉ, escalader au développeur' }}
      </div>
      <h3>Historique des statuts</h3>
      @for (h of t.history; track $index) { <div class="mono">{{ h.at | date:'dd/MM HH:mm' }} · {{ h.status }} · {{ h.actor }}</div> }
      @if (t.manualReview) {
        <div class="banner warn" style="margin-top:12px">Cette transaction est en revue manuelle (appel fournisseur ambigu). Vérifiez le statut chez le fournisseur avant toute action. Aucun nouvel envoi n’est déclenché.</div>
        @if (canReconcile()) {
          <div class="field"><label>Motif obligatoire (journalisé dans l’audit)</label><textarea pInputTextarea rows="2" [(ngModel)]="reason"></textarea></div>
          <p-button label="Réconcilier après vérification externe" icon="pi pi-check" [loading]="busy()" [disabled]="reason.trim().length < 10" (onClick)="reconcile(t)" />
        }
      }
    }
  </p-dialog>`
})
export class TransactionsComponent implements OnInit {
  private api = inject(AdminApiService); private auth = inject(AuthService); private notif = inject(NotificationService);
  rows = signal<Transaction[]>([]); loading = signal(true); sel = signal<Transaction | null>(null); busy = signal(false);
  q = ''; dir: string | null = null; status: string | null = null; net: string | null = null; manual: boolean | null = null; reason = '';
  dirs = [{ l: 'Crypto → Mobile Money', v: 'CRYPTO_TO_MOBILE_MONEY' }, { l: 'Mobile Money → Crypto', v: 'MOBILE_MONEY_TO_CRYPTO' }];
  yn = [{ l: 'Oui', v: true }, { l: 'Non', v: false }];
  invariant = checkInvariant;
  canReconcile = (): boolean => this.auth.hasRole('SUPER_ADMIN', 'OPS_AGENT');
  statuses = (): string[] => [...new Set(this.rows().map(r => r.status))];

  filtered(): Transaction[] {
    const q = this.q.trim().toLowerCase();
    return this.rows().filter(t =>
      (!q || [t.reference, t.txHash, t.providerRef].some(v => v?.toLowerCase().includes(q))) &&
      (!this.dir || t.direction === this.dir) && (!this.status || t.status === this.status) &&
      (!this.net || t.network === this.net) && (this.manual === null || t.manualReview === this.manual));
  }
  ngOnInit(): void { this.load(); }
  load(): void { this.api.transactions().subscribe(r => { this.rows.set(r); this.loading.set(false); }); }
  open(t: Transaction): void { this.reason = ''; this.sel.set(t); }
  reconcile(t: Transaction): void {
    this.busy.set(true);
    this.api.reconcile(t.reference, this.reason.trim()).subscribe({
      next: () => { this.busy.set(false); this.sel.set(null); this.notif.success('Transaction réconciliée.'); this.load(); },
      error: () => this.busy.set(false)
    });
  }
}
