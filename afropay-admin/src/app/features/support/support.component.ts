import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SupportCase, TicketStatus } from '../../core/models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-support', standalone: true,
  imports: [DatePipe, FormsModule, TableModule, ButtonModule, DialogModule, DropdownModule, InputTextareaModule, StatusBadgeComponent],
  template: `
  <h1>Support</h1><p class="sub">Un dossier support ne modifie jamais l’état financier d’une transaction. Les notes sont internes.</p>
  <div class="panel">
    <p-table [value]="rows()" [paginator]="true" [rows]="10">
      <ng-template pTemplate="header"><tr><th>Dossier</th><th>Transaction</th><th>Catégorie</th><th>Priorité</th><th>Statut</th><th>Assigné</th><th>Ouvert le</th><th></th></tr></ng-template>
      <ng-template pTemplate="body" let-t>
        <tr><td class="mono">{{ t.reference }}</td><td class="mono">{{ t.txReference }}</td><td>{{ t.category.replaceAll('_', ' ') }}</td>
          <td><app-status-badge [status]="t.priority" /></td><td><app-status-badge [status]="t.status" /></td><td>{{ t.assignee ?? '—' }}</td>
          <td>{{ t.createdAt | date:'dd/MM/yy HH:mm' }}</td><td><p-button label="Ouvrir" [text]="true" (onClick)="open(t)" /></td></tr>
      </ng-template>
      <ng-template pTemplate="emptymessage"><tr><td colspan="8">Aucun dossier ouvert.</td></tr></ng-template>
    </p-table>
  </div>
  <p-dialog [visible]="!!sel()" (visibleChange)="sel.set(null)" [modal]="true" [style]="{width:'min(620px,95vw)'}" header="Dossier support">
    @if (sel(); as t) {
      <p><strong class="mono">{{ t.reference }}</strong> · {{ t.description }}</p>
      <div class="field"><label>Statut</label><p-dropdown [options]="states" [(ngModel)]="status" /></div>
      <h3>Notes internes</h3>
      @for (n of t.notes; track $index) { <div class="banner ok">{{ n }}</div> } @empty { <p class="sub">Aucune note.</p> }
      <div class="field"><label>Nouvelle note</label><textarea pInputTextarea rows="2" [(ngModel)]="note"></textarea></div>
      <div style="margin-top:12px"><p-button label="Enregistrer" [loading]="busy()" (onClick)="save(t)" /></div>
    }
  </p-dialog>`
})
export class SupportComponent implements OnInit {
  private api = inject(AdminApiService); private notif = inject(NotificationService);
  rows = signal<SupportCase[]>([]); sel = signal<SupportCase | null>(null); busy = signal(false);
  states: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'WAITING_CUSTOMER', 'RESOLVED', 'CLOSED'];
  status: TicketStatus = 'OPEN'; note = '';
  ngOnInit(): void { this.load(); }
  load(): void { this.api.supportCases().subscribe(r => this.rows.set(r)); }
  open(t: SupportCase): void { this.status = t.status; this.note = ''; this.sel.set(t); }
  save(t: SupportCase): void {
    this.busy.set(true);
    this.api.updateCase(t.id, { status: this.status, note: this.note.trim() || undefined }).subscribe({
      next: u => { this.busy.set(false); this.sel.set(u); this.note = ''; this.notif.success('Dossier mis à jour.'); this.load(); },
      error: () => this.busy.set(false)
    });
  }
}
