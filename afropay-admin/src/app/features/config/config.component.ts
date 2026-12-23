import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { AdminPage, ConfigChange, ConfigParameter } from '../../core/models';

@Component({
  selector: 'app-config', standalone: true,
  imports: [DatePipe, FormsModule, ButtonModule, DialogModule, InputTextModule, InputTextareaModule, TableModule],
  template: `
  <div class="page">
    <div class="page-header">
      <div>
        <span class="eyebrow">Administration</span>
        <h1 class="page-title">Configuration</h1>
        <p class="page-sub">Paramètres administrables de la liste blanche. Les clés API et secrets ne sont jamais exposés ici.</p>
      </div>
    </div>

    <div class="permission-note">
      <i class="pi" [class]="canEdit() ? 'pi-check-circle' : 'pi-lock'"></i>
      @if (canEdit()) {
        <span><strong>Modification autorisée</strong> — chaque changement exige un motif et est journalisé dans l'audit.</span>
      } @else {
        <span><strong>Lecture seule</strong> — la modification est réservée au rôle SUPER_ADMIN.</span>
      }
    </div>

    <section class="panel flush">
      <div class="panel-head">
        <div>
          <div class="panel-title">Paramètres système</div>
          <div class="panel-sub">{{ params().length }} paramètre{{ params().length > 1 ? 's' : '' }} exposé{{ params().length > 1 ? 's' : '' }} par l'API.</div>
        </div>
      </div>
      <p-table [value]="params()" [loading]="loading()" [paginator]="true" [rows]="15" styleClass="p-datatable-sm">
        <ng-template pTemplate="header"><tr>
          <th>Clé</th><th>Valeur</th><th>Type</th><th class="right">Bornes</th><th>Unité</th><th>Description</th><th>Dernière modification</th><th class="right">Actions</th>
        </tr></ng-template>
        <ng-template pTemplate="body" let-p>
          <tr>
            <td class="mono key">{{ p.key }}</td>
            <td class="mono value">{{ p.value ?? '—' }}</td>
            <td class="mono">{{ p.type }}</td>
            <td class="right num">
              @if (p.min !== undefined || p.max !== undefined) {
                {{ p.min ?? '−∞' }} … {{ p.max ?? '+∞' }}
              } @else { <span class="faint">—</span> }
            </td>
            <td>{{ p.unit ?? '—' }}</td>
            <td class="desc">{{ p.description ?? '—' }}</td>
            <td class="nowrap num">{{ p.updatedAt ? (p.updatedAt | date:'dd/MM/yy HH:mm:ss') : '—' }}</td>
            <td class="right">
              <div class="cell-actions">
                @if (canEdit()) {
                  <p-button label="Modifier" size="small" icon="pi pi-pencil" [text]="true" (onClick)="openEdit(p)" />
                }
                <p-button label="Historique" size="small" severity="secondary" [outlined]="true" (onClick)="openHistory(p)" />
              </div>
            </td>
          </tr>
        </ng-template>
        <ng-template pTemplate="emptymessage"><tr><td colspan="8" class="empty-cell">Aucun paramètre administrable.</td></tr></ng-template>
      </p-table>
    </section>

    <p-dialog [visible]="!!cur()" (visibleChange)="cur.set(null)" [modal]="true" [style]="{width:'min(560px,95vw)'}"
      header="Modifier le paramètre">
      @if (cur(); as p) {
        <dl class="kv compact">
          <dt>Clé</dt><dd class="mono">{{ p.key }}</dd>
          <dt>Description</dt><dd>{{ p.description ?? '—' }}</dd>
          <dt>Type / bornes</dt><dd class="mono">{{ p.type }} {{ p.min ?? '' }} … {{ p.max ?? '' }} {{ p.unit ?? '' }}</dd>
          <dt>Valeur actuelle</dt><dd class="mono">{{ p.value ?? '—' }}</dd>
        </dl>
        <div class="field" style="margin-top:14px">
          <label for="cfg-value">Nouvelle valeur (30 caractères max.)</label>
          <input id="cfg-value" pInputText class="mono" maxlength="30" [(ngModel)]="editValue" />
        </div>
        <div class="field" style="margin-top:12px">
          <label for="cfg-reason">Motif obligatoire (journalisé dans l'audit, 500 caractères max.)</label>
          <textarea id="cfg-reason" pInputTextarea rows="3" maxlength="500" [(ngModel)]="editReason"></textarea>
        </div>
        <div class="dialog-actions">
          <p-button label="Annuler" severity="secondary" [text]="true" (onClick)="cur.set(null)" />
          <p-button label="Enregistrer" icon="pi pi-check" [loading]="busy()"
            [disabled]="!canSave()" (onClick)="save()" />
        </div>
      }
    </p-dialog>

    <p-dialog [visible]="!!histKey()" (visibleChange)="closeHistory($event)" [modal]="true" [style]="{width:'min(900px,96vw)'}"
      [header]="'Historique — ' + (histKey() ?? '')">
      <p-table [value]="history()?.content ?? []" [lazy]="true" [paginator]="true" [rows]="20"
        [totalRecords]="history()?.totalElements ?? 0" [first]="histPage() * 20"
        [loading]="histLoading()" (onLazyLoad)="onHistoryLazy($event)" styleClass="p-datatable-sm">
        <ng-template pTemplate="header"><tr>
          <th>Date</th><th>Ancienne valeur</th><th>Nouvelle valeur</th><th>Motif</th><th>Admin (ID)</th>
        </tr></ng-template>
        <ng-template pTemplate="body" let-c>
          <tr>
            <td class="nowrap num">{{ c.changedAt | date:'dd/MM/yy HH:mm:ss' }}</td>
            <td class="mono">{{ c.oldValue ?? '—' }}</td>
            <td class="mono">{{ c.newValue ?? '—' }}</td>
            <td>{{ c.reason ?? '—' }}</td>
            <td class="mono">{{ c.adminId ?? '—' }}</td>
          </tr>
        </ng-template>
        <ng-template pTemplate="emptymessage"><tr><td colspan="5" class="empty-cell">Aucune modification enregistrée pour ce paramètre.</td></tr></ng-template>
      </p-table>
    </p-dialog>
  </div>`,
  styles: [`
  .key { color: var(--text); font-weight: 500; }
  .value { color: var(--brand); font-weight: 600; }
  .desc { max-width: 320px; color: var(--text-secondary); font-size: 12.5px; }
  .cell-actions { display: inline-flex; gap: 4px; justify-content: flex-end; flex-wrap: wrap; }
  .dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 16px; }
  .empty-cell { text-align: center; color: var(--text-muted); padding: 24px !important; }
  `]
})
export class ConfigComponent implements OnInit {
  private api = inject(AdminApiService);
  private auth = inject(AuthService);
  private notif = inject(NotificationService);

  params = signal<ConfigParameter[]>([]);
  loading = signal(true);

  cur = signal<ConfigParameter | null>(null);
  editValue = '';
  editReason = '';
  busy = signal(false);

  histKey = signal<string | null>(null);
  history = signal<AdminPage<ConfigChange> | null>(null);
  histPage = signal(0);
  histLoading = signal(false);

  canEdit = (): boolean => this.auth.can('config.update');
  canSave = (): boolean => this.editValue.trim().length > 0 && this.editReason.trim().length > 0;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.configParams().subscribe({
      next: p => { this.params.set(p); this.loading.set(false); },
      error: () => this.loading.set(false)
    });
  }

  openEdit(p: ConfigParameter): void {
    this.editValue = p.value ?? '';
    this.editReason = '';
    this.cur.set(p);
  }

  save(): void {
    const p = this.cur();
    if (!p || !this.canSave()) return;
    this.busy.set(true);
    this.api.updateConfig(p.key, this.editValue.trim(), this.editReason.trim()).subscribe({
      next: () => {
        this.busy.set(false);
        this.cur.set(null);
        this.notif.success(`${p.key} mis à jour et audité.`);
        this.load();
      },
      error: () => this.busy.set(false)
    });
  }

  openHistory(p: ConfigParameter): void {
    this.histKey.set(p.key);
    this.history.set(null);
    this.histPage.set(0);
    this.loadHistory(p.key, 0);
  }

  closeHistory(visible: boolean): void {
    if (!visible) {
      this.histKey.set(null);
      this.history.set(null);
    }
  }

  onHistoryLazy(event: TableLazyLoadEvent): void {
    const key = this.histKey();
    if (!key) return;
    const rows = event.rows ?? 20;
    const first = event.first ?? 0;
    this.loadHistory(key, Math.floor(first / rows));
  }

  private loadHistory(key: string, page: number): void {
    this.histLoading.set(true);
    this.api.configHistory(key, page, 20).subscribe({
      next: h => { this.history.set(h); this.histPage.set(h.page); this.histLoading.set(false); },
      error: () => this.histLoading.set(false)
    });
  }
}
