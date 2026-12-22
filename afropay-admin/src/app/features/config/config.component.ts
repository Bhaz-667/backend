import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DropdownModule } from 'primeng/dropdown';
import { InputSwitchModule } from 'primeng/inputswitch';
import { InputTextModule } from 'primeng/inputtext';
import { TabViewModule } from 'primeng/tabview';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { AuditLog, BlacklistEntry, Channel, ConfigParam } from '../../core/models';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-config', standalone: true,
  imports: [DatePipe, FormsModule, ButtonModule, DropdownModule, InputSwitchModule, InputTextModule, TabViewModule, TableModule, StatusBadgeComponent],
  template: `
  <h1>Configuration</h1><p class="sub">{{ canEdit() ? 'Toute modification est auditée.' : 'Lecture seule pour votre rôle.' }} Les clés API et secrets ne sont jamais gérés ici.</p>
  <p-tabView>
    <p-tabPanel header="Canaux">
      <div class="banner warn">Ne rouvrez les retraits d’un réseau qu’après preuve que le fournisseur permet le transfert sortant.</div>
      <p-table [value]="channels()">
        <ng-template pTemplate="header"><tr><th>Canal</th><th>Type</th><th>Dépôts / encaissements</th><th>Retraits / décaissements</th><th>Confirmations</th></tr></ng-template>
        <ng-template pTemplate="body" let-c><tr><td>{{ c.label }}<div class="mono sub" style="margin:0">{{ c.code }}</div></td><td>{{ c.kind }}</td>
          <td><p-inputSwitch [(ngModel)]="c.depositsEnabled" [disabled]="!canEdit()" (onChange)="saveChannel(c)" /></td>
          <td><p-inputSwitch [(ngModel)]="c.withdrawalsEnabled" [disabled]="!canEdit()" (onChange)="saveChannel(c)" /></td><td class="mono">{{ c.confirmations ?? '—' }}</td></tr></ng-template>
      </p-table>
    </p-tabPanel>
    <p-tabPanel header="Paramètres">
      <p-table [value]="params()">
        <ng-template pTemplate="header"><tr><th>Clé</th><th>Valeur</th><th></th></tr></ng-template>
        <ng-template pTemplate="body" let-p><tr><td class="mono">{{ p.key }}</td><td><input pInputText class="mono" [(ngModel)]="p.value" [disabled]="!canEdit()" /></td>
          <td>@if (canEdit()) { <p-button label="Enregistrer" size="small" (onClick)="saveParam(p)" /> }</td></tr></ng-template>
      </p-table>
      <p class="sub" style="margin-top:12px">Une nouvelle commission ou un nouveau plafond ne s’applique qu’aux transactions futures.</p>
    </p-tabPanel>
    <p-tabPanel header="Liste noire">
      @if (canEdit()) {
        <div class="row panel">
          <div class="field"><label>Type</label><p-dropdown [options]="types" [(ngModel)]="nb.type" /></div>
          <div class="field"><label>Valeur</label><input pInputText class="mono" [(ngModel)]="nb.value" /></div>
          <div class="field"><label>Sévérité</label><p-dropdown [options]="['LOW','MEDIUM','HIGH']" [(ngModel)]="nb.severity" /></div>
          <div class="field" style="flex:1"><label>Motif obligatoire</label><input pInputText [(ngModel)]="nb.reason" /></div>
          <p-button label="Ajouter" [disabled]="!nb.value.trim() || nb.reason.trim().length < 5" (onClick)="addBl()" />
        </div>
      }
      <p-table [value]="blacklist()">
        <ng-template pTemplate="header"><tr><th>Type</th><th>Valeur</th><th>Sévérité</th><th>Motif</th><th>Actif</th><th></th></tr></ng-template>
        <ng-template pTemplate="body" let-b><tr><td>{{ b.type }}</td><td class="mono">{{ b.value }}</td><td><app-status-badge [status]="b.severity" /></td><td>{{ b.reason }}</td><td>{{ b.active ? 'Oui' : 'Non' }}</td>
          <td>@if (canEdit() && b.active) { <p-button label="Désactiver" size="small" severity="danger" [outlined]="true" (onClick)="deact(b)" /> }</td></tr></ng-template>
      </p-table>
    </p-tabPanel>
    <p-tabPanel header="Journal d’audit">
      <p-table [value]="audit()" [paginator]="true" [rows]="10">
        <ng-template pTemplate="header"><tr><th>Date</th><th>Admin</th><th>Action</th><th>Entité</th><th>Résultat</th><th>Motif</th><th>IP</th></tr></ng-template>
        <ng-template pTemplate="body" let-a><tr><td>{{ a.at | date:'dd/MM/yy HH:mm:ss' }}</td><td>{{ a.admin }}</td><td class="mono">{{ a.action }}</td><td class="mono">{{ a.entity }}</td>
          <td><app-status-badge [status]="a.outcome === 'SUCCESS' ? 'COMPLETED' : 'FAILED'" /></td><td>{{ a.reason ?? '' }}</td><td class="mono">{{ a.ip }}</td></tr></ng-template>
      </p-table>
    </p-tabPanel>
  </p-tabView>`
})
export class ConfigComponent implements OnInit {
  private api = inject(AdminApiService); private auth = inject(AuthService); private notif = inject(NotificationService);
  channels = signal<Channel[]>([]); params = signal<ConfigParam[]>([]); blacklist = signal<BlacklistEntry[]>([]); audit = signal<AuditLog[]>([]);
  types: BlacklistEntry['type'][] = ['WALLET_ADDRESS', 'PHONE_NUMBER', 'IP_ADDRESS'];
  nb = { type: 'WALLET_ADDRESS' as BlacklistEntry['type'], value: '', severity: 'MEDIUM' as BlacklistEntry['severity'], reason: '' };
  canEdit = (): boolean => this.auth.hasRole('SUPER_ADMIN');
  ngOnInit(): void { this.load(); }
  load(): void {
    this.api.channels().subscribe(r => this.channels.set(r)); this.api.params().subscribe(r => this.params.set(r));
    this.api.blacklist().subscribe(r => this.blacklist.set(r)); this.api.auditLogs().subscribe(r => this.audit.set(r));
  }
  saveChannel(c: Channel): void { this.api.updateChannel(c).subscribe(() => { this.notif.success(`Canal ${c.code} mis à jour.`); this.load(); }); }
  saveParam(p: ConfigParam): void {
    const n = Number(p.value);
    if (!p.value.trim() || Number.isNaN(n) || n < 0) { this.notif.error('Valeur numérique positive requise.'); return; }
    if (p.key === 'COMMISSION_RATE' && n > 0.1) { this.notif.error('Commission limitée à 10 % maximum.'); return; }
    if (p.key === 'TRANSACTION_MAX_AMOUNT_FCFA' && !Number.isInteger(n)) { this.notif.error('Le plafond doit être un entier.'); return; }
    this.api.updateParam(p.key, p.value.trim()).subscribe(() => { this.notif.success(`${p.key} enregistré.`); this.load(); });
  }
  addBl(): void { this.api.addBlacklist({ ...this.nb, value: this.nb.value.trim(), reason: this.nb.reason.trim() }).subscribe(() => { this.nb.value = ''; this.nb.reason = ''; this.notif.success('Entrée ajoutée.'); this.load(); }); }
  deact(b: BlacklistEntry): void { this.api.deactivateBlacklist(b.id).subscribe(() => { this.notif.success('Entrée désactivée.'); this.load(); }); }
}
