import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { TableModule } from 'primeng/table';
import { TabViewModule } from 'primeng/tabview';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import {
  AdminTransactionActionResponse, NoteResponse, Operator, StatusHistoryEntry, TransactionDetail,
  TransactionLedger, WebhookLog
} from '../../core/models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

type ActionType = 'FORCE_COMPLETE' | 'FORCE_REFUND' | 'MARK_REFUND_EXECUTED' | 'RECONCILE';

@Component({
  selector: 'app-transaction-detail', standalone: true,
  imports: [
    DatePipe, FormsModule, RouterLink, ButtonModule, DialogModule, InputTextModule,
    InputTextareaModule, TableModule, TabViewModule, StatusBadgeComponent, FcfaPipe, UsdtPipe
  ],
  template: `
  <div class="page">
    <div class="page-header">
      <div>
        <a class="link-inline back-link" routerLink="/transactions"><i class="pi pi-arrow-left"></i> Retour aux transactions</a>
        <h1 class="page-title"><span class="mono">{{ reference() }}</span></h1>
        <p class="page-sub">Dossier complet : données de la transaction, résolution, historique, ledger, webhooks et notes internes.</p>
      </div>
      @if (detail(); as d) {
        <div class="header-actions">
          <app-status-badge [status]="d.status" />
          @if (d.manualReview) { <span class="status warn">Revue manuelle</span> }
        </div>
      }
    </div>

    @if (actionResult(); as ar) {
      <div class="banner ok">
        <i class="pi pi-check-circle"></i>
        <span>
          <strong>Action appliquée :</strong> {{ ar.reference }} — {{ ar.previousStatus ?? '—' }} → {{ ar.status }}.
          @if (ar.replayed) { <span> Rejeu idempotent : aucune écriture supplémentaire.</span> }
          @if (ar.refundState) { <span> Remboursement : {{ ar.refundState }}.</span> }
          @if (ar.refundExecuted) { <span> Exécuté{{ ar.refundExecutedAt ? ' le ' + (ar.refundExecutedAt | date:'dd/MM/yy HH:mm') : '' }}.</span> }
          @if (ar.auditLogId) { <span class="mono"> Audit : {{ ar.auditLogId }}</span> }
          @if (ar.correlationId) { <span class="mono"> Corrélation : {{ ar.correlationId }}</span> }
        </span>
      </div>
    }

    @if (detail(); as d) {
      @if (d.manualReview) {
        <div class="banner warn">
          <i class="pi pi-exclamation-triangle"></i>
          <span>Transaction en <strong>revue manuelle</strong> : vérifiez le statut chez le fournisseur avant toute action. Aucun nouvel envoi n'est déclenché par la réconciliation.</span>
        </div>
      }

      <div class="metric-strip">
        <div>
          <div class="metric-label">Montant FCFA</div>
          <div class="metric-value">{{ d.amountFcfa | fcfa }}</div>
        </div>
        <div>
          <div class="metric-label">Montant USDT</div>
          <div class="metric-value">{{ d.amountUsdt | usdt }}</div>
        </div>
        <div>
          <div class="metric-label">Sens</div>
          <div class="metric-value">{{ d.direction === 'CRYPTO_TO_MOBILE_MONEY' ? 'Crypto → Mobile Money' : 'Mobile Money → Crypto' }}</div>
        </div>
        <div>
          <div class="metric-label">Créée le</div>
          <div class="metric-value">{{ d.createdAt | date:'dd/MM/yy HH:mm' }}</div>
        </div>
      </div>

      <div class="detail-grid">
        <section class="panel">
          <div class="panel-head">
            <div>
              <div class="panel-title">Identification & réseau</div>
              <div class="panel-sub">Références techniques et coordonnées de destination.</div>
            </div>
          </div>
          <dl class="kv compact">
            <dt>Référence</dt><dd class="mono">{{ d.reference }}</dd>
            <dt>Statut</dt><dd><app-status-badge [status]="d.status" /></dd>
            <dt>Réseau</dt><dd class="mono">{{ d.networkCode ?? '—' }}</dd>
            <dt>Opérateur</dt><dd class="mono">{{ d.operator ?? '—' }}</dd>
            <dt>Téléphone</dt><dd class="mono">{{ d.phone ?? '—' }}</dd>
            <dt>Adresse de réception</dt><dd class="mono break">{{ d.receptionAddress ?? '—' }}</dd>
            <dt>Adresse de dépôt</dt><dd class="mono break">{{ d.depositAddress ?? '—' }}</dd>
            <dt>Hash on-chain</dt><dd class="mono break">{{ d.onChainTxHash ?? '—' }}</dd>
            <dt>Référence payout</dt><dd class="mono break">{{ d.payoutProviderReference ?? '—' }}</dd>
          </dl>
          <div class="data-note">
            Les champs taux, commission et net ne sont pas exposés par le DTO détail ; les contrôles d'invariant correspondants sont masqués.
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <div class="panel-title">Traitement & remboursement</div>
              <div class="panel-sub">Marqueurs d'ambiguïté, exécution et horodatages.</div>
            </div>
          </div>
          <dl class="kv compact">
            <dt>Marqueur d'ambiguïté</dt><dd>{{ d.payoutAttemptMarkerSet ? 'Oui' : 'Non' }}</dd>
            <dt>Tentative crypto payout</dt><dd>{{ d.cryptoPayoutAttemptedAt ? (d.cryptoPayoutAttemptedAt | date:'dd/MM/yy HH:mm:ss') : '—' }}</dd>
            <dt>Payout demandé le</dt><dd>{{ d.payoutRequestedAt ? (d.payoutRequestedAt | date:'dd/MM/yy HH:mm:ss') : '—' }}</dd>
            <dt>Motif d'échec</dt><dd>{{ d.failureReason ?? '—' }}</dd>
            <dt>État remboursement</dt>
            <dd>
              @if (d.refundState) { <app-status-badge [status]="d.refundState" /> } @else { — }
            </dd>
            <dt>Remboursement exécuté</dt><dd>{{ d.refundExecuted ? 'Oui' : 'Non' }}</dd>
            <dt>Exécuté le</dt><dd>{{ d.refundExecutedAt ? (d.refundExecutedAt | date:'dd/MM/yy HH:mm:ss') : '—' }}</dd>
            <dt>Preuve de remboursement</dt><dd class="mono break">{{ d.refundProofReference ?? '—' }}</dd>
            <dt>Exécuté par</dt><dd class="mono">{{ d.refundExecutedBy ?? '—' }}</dd>
            <dt>Mise à jour le</dt><dd>{{ d.updatedAt ? (d.updatedAt | date:'dd/MM/yy HH:mm:ss') : '—' }}</dd>
          </dl>
        </section>
      </div>

      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">Actions de résolution</div>
            <div class="panel-sub">Actions autorisées pour votre rôle et l'état courant, telles que retournées par l'API.</div>
          </div>
          <div class="chip-row">
            @for (a of d.availableActions ?? []; track a) {
              <span class="chip mono">{{ a }}</span>
            } @empty {
              <span class="faint">Aucune action serveur</span>
            }
          </div>
        </div>
        <div class="action-row">
          @if (hasAction('FORCE_COMPLETE')) {
            <p-button label="Forcer COMPLETED" icon="pi pi-check" severity="success" (onClick)="openAction('FORCE_COMPLETE')" />
          }
          @if (hasAction('FORCE_REFUND')) {
            <p-button label="Forcer remboursement" icon="pi pi-replay" severity="danger" (onClick)="openAction('FORCE_REFUND')" />
          }
          @if (hasAction('MARK_REFUND_EXECUTED')) {
            <p-button label="Enregistrer l'exécution" icon="pi pi-verified" (onClick)="openAction('MARK_REFUND_EXECUTED')" />
          }
          @if (hasAction('RECONCILE')) {
            <p-button label="Réconcilier" icon="pi pi-sync" severity="secondary" [outlined]="true" (onClick)="openAction('RECONCILE')" />
          }
          @if (!hasAction('FORCE_COMPLETE') && !hasAction('FORCE_REFUND') && !hasAction('MARK_REFUND_EXECUTED') && !hasAction('RECONCILE')) {
            <span class="permission-note" style="margin:0">
              <i class="pi pi-lock"></i>
              Aucune action financière disponible pour votre rôle ou l'état courant.
            </span>
          }
        </div>
      </section>

      <section class="panel">
        <p-tabView styleClass="detail-tabs">
          <p-tabPanel header="Historique admin">
            <p-table [value]="history()" [paginator]="history().length > 10" [rows]="10" styleClass="p-datatable-sm">
              <ng-template pTemplate="header"><tr>
                <th>Date</th><th>Action</th><th>Admin</th><th>Transition</th><th>Motif</th><th>Corrélation</th>
              </tr></ng-template>
              <ng-template pTemplate="body" let-h>
                <tr>
                  <td class="nowrap num">{{ h.at | date:'dd/MM/yy HH:mm:ss' }}</td>
                  <td class="mono">{{ h.action }}</td>
                  <td>{{ h.adminEmail ?? '—' }}</td>
                  <td class="mono nowrap">{{ h.fromStatus ?? '—' }} → {{ h.toStatus ?? '—' }}</td>
                  <td>{{ h.reason ?? '—' }}</td>
                  <td class="mono">{{ h.correlationId ?? '—' }}</td>
                </tr>
              </ng-template>
              <ng-template pTemplate="emptymessage"><tr><td colspan="6" class="empty-cell">Aucun événement de statut back-office.</td></tr></ng-template>
            </p-table>
          </p-tabPanel>

          <p-tabPanel header="Ledger">
            @if (ledger(); as l) {
              @if (l.openRefundPayableCurrency) {
                <div class="banner warn">
                  <i class="pi pi-book"></i>
                  <span>Créance <span class="mono">REFUND_PAYABLE</span> encore ouverte :
                    <strong class="mono">
                      @if (l.openRefundPayableCurrency === 'XOF') {
                        {{ l.openRefundPayableAmount | fcfa }}
                      } @else {
                        {{ l.openRefundPayableAmount | usdt }}
                      }
                    </strong>
                    ({{ l.openRefundPayableCurrency }})
                  </span>
                </div>
              }
              <p-table [value]="l.entries" [paginator]="l.entries.length > 10" [rows]="10" styleClass="p-datatable-sm">
                <ng-template pTemplate="header"><tr>
                  <th>Date</th><th>Type</th><th>Compte</th><th>Devise</th><th class="right">Montant</th><th>Description</th>
                </tr></ng-template>
                <ng-template pTemplate="body" let-e>
                  <tr>
                    <td class="nowrap num">{{ e.createdAt | date:'dd/MM/yy HH:mm:ss' }}</td>
                    <td class="mono">{{ e.entryType }}</td>
                    <td class="mono">{{ e.account }}</td>
                    <td class="mono">{{ e.currency }}</td>
                    <td class="right num">{{ e.currency === 'XOF' ? (e.amount | fcfa) : (e.amount | usdt) }}</td>
                    <td>{{ e.description ?? '—' }}</td>
                  </tr>
                </ng-template>
                <ng-template pTemplate="emptymessage"><tr><td colspan="6" class="empty-cell">Aucune écriture comptable pour cette transaction.</td></tr></ng-template>
              </p-table>
            } @else {
              <p class="page-sub" style="margin:0">Chargement du ledger…</p>
            }
          </p-tabPanel>

          <p-tabPanel header="Webhooks / IPN">
            <p-table [value]="webhooks()" [paginator]="webhooks().length > 10" [rows]="10" styleClass="p-datatable-sm">
              <ng-template pTemplate="header"><tr>
                <th>Reçu le</th><th>Source</th><th>Statut</th><th>Payload brut</th>
              </tr></ng-template>
              <ng-template pTemplate="body" let-w>
                <tr>
                  <td class="nowrap num">{{ w.receivedAt | date:'dd/MM/yy HH:mm:ss' }}</td>
                  <td class="mono">{{ w.source }}</td>
                  <td><app-status-badge [status]="w.status" /></td>
                  <td>
                    @if (w.rawPayload) {
                      <pre class="pre">{{ w.rawPayload }}</pre>
                    } @else {
                      <span class="faint">Payload brut non exposé pour votre rôle (SUPER_ADMIN / FINANCE_OPERATOR uniquement).</span>
                    }
                  </td>
                </tr>
              </ng-template>
              <ng-template pTemplate="emptymessage"><tr><td colspan="4" class="empty-cell">Aucun webhook/IPN reçu pour cette transaction.</td></tr></ng-template>
            </p-table>
          </p-tabPanel>

          <p-tabPanel header="Notes internes">
            <p-table [value]="notes()" styleClass="p-datatable-sm">
              <ng-template pTemplate="header"><tr><th>Date</th><th>Auteur</th><th>Note</th></tr></ng-template>
              <ng-template pTemplate="body" let-n>
                <tr>
                  <td class="nowrap num">{{ n.createdAt | date:'dd/MM/yy HH:mm:ss' }}</td>
                  <td>{{ n.authorEmail }}</td>
                  <td>{{ n.note }}</td>
                </tr>
              </ng-template>
              <ng-template pTemplate="emptymessage"><tr><td colspan="3" class="empty-cell">Aucune note interne.</td></tr></ng-template>
            </p-table>
            @if (hasAction('ADD_NOTE')) {
              <div class="note-composer">
                <div class="field">
                  <label for="note-text">Nouvelle note interne (500 caractères max., sans effet financier)</label>
                  <textarea id="note-text" pInputTextarea rows="3" maxlength="500" [(ngModel)]="noteText"></textarea>
                </div>
                <div class="row-between" style="margin-top:8px">
                  <small class="faint">{{ noteText.length }}/500</small>
                  <p-button label="Ajouter la note" icon="pi pi-plus" [loading]="busyNote()"
                    [disabled]="noteText.trim().length === 0" (onClick)="addNote()" />
                </div>
              </div>
            } @else {
              <p class="permission-note" style="margin-top:14px">
                <i class="pi pi-lock"></i>
                Votre rôle ne permet pas d'ajouter de note interne.
              </p>
            }
          </p-tabPanel>
        </p-tabView>
      </section>
    } @else if (loading()) {
      <div class="panel loading-panel"><i class="pi pi-spin pi-spinner"></i> Chargement de la transaction…</div>
    } @else {
      <div class="panel">Transaction introuvable ou accès refusé.</div>
    }

    <p-dialog [visible]="actionDialog() !== null" (visibleChange)="onDialogVisible($event)" [modal]="true"
      [style]="{width:'min(620px,95vw)'}" [header]="actionTitle()">
      @if (actionDialog() === 'FORCE_COMPLETE') {
        <div class="banner warn"><i class="pi pi-exclamation-triangle"></i>
          <span>Résolution positive : la transaction passe à COMPLETED. Vérifiez d'abord le fournisseur.</span></div>
        <div class="field"><label>Motif obligatoire (500 max.)</label>
          <textarea pInputTextarea rows="2" maxlength="500" [(ngModel)]="forceReason"></textarea></div>
        <div class="field" style="margin-top:10px"><label>Référence fournisseur payout obligatoire</label>
          <input pInputText class="mono" maxlength="100" [(ngModel)]="forceProviderReference" /></div>
        <div class="field" style="margin-top:10px">
          <label>Hash on-chain {{ detail()?.direction === 'MOBILE_MONEY_TO_CRYPTO' ? '(obligatoire en Flux 2)' : '(optionnel en Flux 1)' }}</label>
          <input pInputText class="mono" maxlength="100" [(ngModel)]="forceTxHash" /></div>
      }
      @if (actionDialog() === 'FORCE_REFUND') {
        <div class="banner warn"><i class="pi pi-exclamation-triangle"></i>
          <span>Résolution négative : la transaction passe à REFUNDED avec créance REFUND_PAYABLE ouverte.</span></div>
        <div class="field"><label>Motif obligatoire (500 max.)</label>
          <textarea pInputTextarea rows="2" maxlength="500" [(ngModel)]="refundReason"></textarea></div>
        <label class="checkbox-row">
          <input type="checkbox" [(ngModel)]="confirmNothingSent" />
          <span>Je confirme qu'aucun versement sortant n'a été effectué.</span>
        </label>
      }
      @if (actionDialog() === 'MARK_REFUND_EXECUTED') {
        <div class="banner warn"><i class="pi pi-exclamation-triangle"></i>
          <span>Enregistre la preuve d'exécution et solde la créance REFUND_PAYABLE.</span></div>
        <div class="field"><label>Motif obligatoire (500 max.)</label>
          <textarea pInputTextarea rows="2" maxlength="500" [(ngModel)]="markReason"></textarea></div>
        <div class="field" style="margin-top:10px"><label>Type de preuve (imposé par le flux)</label>
          <input pInputText class="mono" readonly [value]="markProofType()" /></div>
        <div class="field" style="margin-top:10px"><label>Référence de preuve obligatoire (réf. transfert MM ou hash on-chain)</label>
          <input pInputText class="mono" maxlength="100" [(ngModel)]="markProofReference" /></div>
      }
      @if (actionDialog() === 'RECONCILE') {
        <div class="banner warn"><i class="pi pi-exclamation-triangle"></i>
          <span>Relecture du statut chez le fournisseur uniquement ; n'initie jamais d'envoi.</span></div>
        <div class="field"><label>Motif obligatoire (500 max.)</label>
          <textarea pInputTextarea rows="2" maxlength="500" [(ngModel)]="reconcileReason"></textarea></div>
      }
      <div class="dialog-actions">
        <p-button label="Annuler" severity="secondary" [text]="true" (onClick)="actionDialog.set(null)" />
        <p-button label="Confirmer" icon="pi pi-check" [loading]="busy()" [disabled]="!canSubmitAction()" (onClick)="submitAction()" />
      </div>
    </p-dialog>
  </div>`,
  styles: [`
  .back-link { margin-bottom: 10px; }
  .data-note { margin-top: 14px; padding-top: 10px; border-top: 1px solid var(--border); color: var(--text-muted); font-size: 11.5px; line-height: 1.55; }
  .action-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .empty-cell { text-align: center; color: var(--text-muted); padding: 22px !important; }
  .note-composer { margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--border); }
  .loading-panel { display: flex; align-items: center; gap: 8px; color: var(--text-muted); font-size: 13px; }
  .dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 16px; }
  ::ng-deep .detail-tabs .p-tabview-nav { box-shadow: none; }
  ::ng-deep .detail-tabs .p-tabview-nav li .p-tabview-nav-link { padding-left: 10px; padding-right: 10px; }
  `]
})
export class TransactionDetailComponent implements OnInit {
  private api = inject(AdminApiService);
  private auth = inject(AuthService);
  private notif = inject(NotificationService);
  private route = inject(ActivatedRoute);

  reference = signal('');
  detail = signal<TransactionDetail | null>(null);
  history = signal<StatusHistoryEntry[]>([]);
  ledger = signal<TransactionLedger | null>(null);
  webhooks = signal<WebhookLog[]>([]);
  notes = signal<NoteResponse[]>([]);
  loading = signal(true);
  busy = signal(false);
  busyNote = signal(false);
  actionDialog = signal<ActionType | null>(null);
  actionResult = signal<AdminTransactionActionResponse | null>(null);

  // Formulaires d'action
  forceReason = '';
  forceProviderReference = '';
  forceTxHash = '';
  refundReason = '';
  confirmNothingSent = false;
  markReason = '';
  markProofReference = '';
  reconcileReason = '';
  noteText = '';

  private operators: Operator[] = ['MIXX_BY_YAS', 'MOOV_AFRICA', 'MTN_MOMO', 'ORANGE_MONEY', 'WAVE'];

  markProofType = computed<'MOBILE_MONEY_TRANSFER' | 'ON_CHAIN_TRANSFER'>(() =>
    this.detail()?.direction === 'MOBILE_MONEY_TO_CRYPTO' ? 'MOBILE_MONEY_TRANSFER' : 'ON_CHAIN_TRANSFER'
  );

  actionTitle = computed(() => {
    switch (this.actionDialog()) {
      case 'FORCE_COMPLETE': return 'Forcer COMPLETED';
      case 'FORCE_REFUND': return 'Forcer remboursement';
      case 'MARK_REFUND_EXECUTED': return "Enregistrer l'exécution du remboursement";
      case 'RECONCILE': return 'Réconcilier avec le fournisseur';
      default: return 'Action';
    }
  });

  ngOnInit(): void {
    const ref = this.route.snapshot.paramMap.get('reference');
    if (ref) {
      this.reference.set(ref);
      this.loadAll(ref);
    } else {
      this.loading.set(false);
    }
  }

  hasAction(action: string): boolean {
    if (!(this.detail()?.availableActions ?? []).includes(action)) return false;
    if (action === 'ADD_NOTE') return this.auth.can('transactions.note');
    if (action === 'FORCE_COMPLETE' || action === 'FORCE_REFUND'
      || action === 'MARK_REFUND_EXECUTED' || action === 'RECONCILE') {
      return this.auth.can('transactions.resolve');
    }
    return false;
  }

  private loadAll(ref: string): void {
    this.loading.set(true);
    this.api.getTransaction(ref).subscribe({
      next: d => { this.detail.set(d); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
    this.api.transactionStatusHistory(ref).subscribe({ next: h => this.history.set(h) });
    this.api.transactionLedger(ref).subscribe({ next: l => this.ledger.set(l) });
    this.api.transactionWebhooks(ref).subscribe({ next: w => this.webhooks.set(w) });
    this.api.transactionNotes(ref).subscribe({ next: n => this.notes.set(n) });
  }

  openAction(action: ActionType): void {
    const d = this.detail();
    this.actionDialog.set(action);
    this.actionResult.set(null);
    this.forceReason = '';
    this.forceProviderReference = d?.payoutProviderReference ?? '';
    this.forceTxHash = d?.onChainTxHash ?? '';
    this.refundReason = '';
    this.confirmNothingSent = false;
    this.markReason = '';
    this.markProofReference = '';
    this.reconcileReason = '';
  }

  onDialogVisible(visible: boolean): void {
    if (!visible) this.actionDialog.set(null);
  }

  canSubmitAction(): boolean {
    switch (this.actionDialog()) {
      case 'FORCE_COMPLETE': {
        const flux2 = this.detail()?.direction === 'MOBILE_MONEY_TO_CRYPTO';
        return this.forceReason.trim().length > 0 &&
          this.forceProviderReference.trim().length >= 4 &&
          (!flux2 || this.forceTxHash.trim().length > 0);
      }
      case 'FORCE_REFUND':
        return this.refundReason.trim().length > 0 && this.confirmNothingSent;
      case 'MARK_REFUND_EXECUTED':
        return this.markReason.trim().length > 0 && this.markProofReference.trim().length >= 4;
      case 'RECONCILE':
        return this.reconcileReason.trim().length > 0;
      default:
        return false;
    }
  }

  submitAction(): void {
    const action = this.actionDialog();
    const ref = this.reference();
    if (!action || !ref || !this.canSubmitAction()) return;

    let request$: Observable<AdminTransactionActionResponse>;
    if (action === 'FORCE_COMPLETE') {
      const flux2 = this.detail()?.direction === 'MOBILE_MONEY_TO_CRYPTO';
      request$ = this.api.forceComplete(ref, {
        reason: this.forceReason.trim(),
        payoutProviderReference: this.forceProviderReference.trim(),
        onChainTxHash: flux2 ? this.forceTxHash.trim() : (this.forceTxHash.trim() || undefined)
      });
    } else if (action === 'FORCE_REFUND') {
      request$ = this.api.forceRefund(ref, {
        reason: this.refundReason.trim(),
        confirmNothingSent: true
      });
    } else if (action === 'MARK_REFUND_EXECUTED') {
      const d = this.detail();
      const operator = d?.direction === 'MOBILE_MONEY_TO_CRYPTO' &&
        d.operator && this.operators.includes(d.operator as Operator)
        ? d.operator as Operator
        : undefined;
      const network = d?.direction === 'CRYPTO_TO_MOBILE_MONEY' &&
        (d.networkCode === 'USDT_TRC20' || d.networkCode === 'USDT_BEP20')
        ? d.networkCode
        : undefined;
      request$ = this.api.markRefundExecuted(ref, {
        reason: this.markReason.trim(),
        proofType: this.markProofType(),
        proofReference: this.markProofReference.trim(),
        operator,
        network
      });
    } else {
      request$ = this.api.reconcile(ref, this.reconcileReason.trim());
    }

    this.busy.set(true);
    request$.subscribe({
      next: res => {
        this.busy.set(false);
        this.actionDialog.set(null);
        this.actionResult.set(res);
        this.notif.success(`Action appliquée : ${res.reference} → ${res.status}${res.replayed ? ' (rejeu)' : ''}.`);
        this.loadAll(ref);
      },
      error: () => this.busy.set(false)
    });
  }

  addNote(): void {
    const ref = this.reference();
    const note = this.noteText.trim();
    if (!ref || !note) return;
    this.busyNote.set(true);
    this.api.addTransactionNote(ref, note).subscribe({
      next: () => {
        this.busyNote.set(false);
        this.noteText = '';
        this.notif.success('Note interne ajoutée.');
        this.api.transactionNotes(ref).subscribe({ next: n => this.notes.set(n) });
      },
      error: () => this.busyNote.set(false)
    });
  }
}
