import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Refund } from '../../core/models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

type Act = 'approve' | 'reject' | 'execute';

@Component({
  selector: 'app-refunds', standalone: true,
  imports: [DatePipe, FormsModule, TableModule, ButtonModule, DialogModule, InputTextModule, StatusBadgeComponent, FcfaPipe, UsdtPipe],
  template: `
  <h1>Remboursements</h1>
  <p class="sub">Maker / Checker : la personne qui demande ne peut pas approuver. REFUNDED n’est attribué qu’avec une preuve d’exécution.</p>
  <div class="panel">
    <p-table [value]="rows()" [paginator]="true" [rows]="10">
      <ng-template pTemplate="header"><tr><th>Réf.</th><th>Transaction</th><th>Type</th><th class="right">Montant</th><th>Statut</th><th>Demandeur</th><th>Approbateur</th><th>Actions</th></tr></ng-template>
      <ng-template pTemplate="body" let-r>
        <tr>
          <td class="mono">{{ r.reference }}</td><td class="mono">{{ r.txReference }}</td><td>{{ r.type === 'CRYPTO' ? 'Crypto' : 'Mobile Money' }}</td>
          <td class="right mono">{{ r.currency === 'XOF' ? (r.amount | fcfa) : (r.amount | usdt) }}</td>
          <td><app-status-badge [status]="r.status" /></td><td>{{ r.requestedBy }}</td><td>{{ r.approvedBy ?? '—' }}</td>
          <td class="row">
            @if (canDecide() && r.status === 'REQUESTED') {
              <p-button label="Approuver" size="small" [disabled]="r.requestedBy === me()" [title]="r.requestedBy === me() ? 'Vous ne pouvez pas approuver votre propre demande' : ''" (onClick)="ask(r, 'approve')" />
              <p-button label="Rejeter" size="small" severity="danger" [outlined]="true" (onClick)="ask(r, 'reject')" />
            }
            @if (canExecute() && r.status === 'APPROVED') { <p-button label="Enregistrer l’exécution" size="small" severity="success" (onClick)="ask(r, 'execute')" /> }
          </td>
        </tr>
      </ng-template>
      <ng-template pTemplate="emptymessage"><tr><td colspan="8">Aucune demande de remboursement.</td></tr></ng-template>
    </p-table>
  </div>
  <p-dialog [visible]="!!cur()" (visibleChange)="cur.set(null)" [modal]="true" [style]="{width:'min(520px,95vw)'}" [header]="titles[act]">
    @if (cur(); as r) {
      <p>{{ r.reference }} · {{ r.reason }}</p><p class="mono">Destination : {{ r.destination }}</p>
      <div class="field">
        <label>{{ act === 'execute' ? 'Preuve : TXID ou référence fournisseur (obligatoire)' : 'Motif (obligatoire, 10 caractères min.)' }}</label>
        <input pInputText [(ngModel)]="text" class="mono" />
      </div>
      <div style="margin-top:12px"><p-button label="Confirmer" [loading]="busy()" [disabled]="text.trim().length < (act === 'execute' ? 6 : 10)" (onClick)="submit(r)" /></div>
    }
  </p-dialog>`
})
export class RefundsComponent implements OnInit {
  private api = inject(AdminApiService); private auth = inject(AuthService); private notif = inject(NotificationService);
  rows = signal<Refund[]>([]); cur = signal<Refund | null>(null); busy = signal(false);
  act: Act = 'approve'; text = '';
  titles: Record<Act, string> = { approve: 'Approuver le remboursement', reject: 'Rejeter le remboursement', execute: 'Enregistrer l’exécution' };
  me = computed(() => this.auth.user()?.email ?? '');
  canDecide = (): boolean => this.auth.hasRole('SUPER_ADMIN', 'FINANCE_ADMIN');
  canExecute = (): boolean => this.auth.hasRole('SUPER_ADMIN', 'FINANCE_ADMIN');
  ngOnInit(): void { this.load(); }
  load(): void { this.api.refunds().subscribe(r => this.rows.set(r)); }
  ask(r: Refund, a: Act): void { this.act = a; this.text = ''; this.cur.set(r); }
  submit(r: Refund): void {
    this.busy.set(true);
    const body = this.act === 'execute' ? { proof: this.text.trim() } : { reason: this.text.trim() };
    this.api.refundAction(r.id, this.act, body).subscribe({
      next: () => { this.busy.set(false); this.cur.set(null); this.notif.success('Action enregistrée et auditée.'); this.load(); },
      error: () => this.busy.set(false)
    });
  }
}
