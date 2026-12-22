import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { DropdownModule } from 'primeng/dropdown';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { TableModule } from 'primeng/table';
import { AdminApiService } from '../../core/services/admin-api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Direction, RateEntry } from '../../core/models';
import { MAX_FCFA, MIN_FCFA, computeQuote } from '../../core/models/finance';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { FcfaPipe } from '../../shared/pipes/fcfa.pipe';
import { UsdtPipe } from '../../shared/pipes/usdt.pipe';

@Component({
  selector: 'app-rates', standalone: true,
  imports: [DatePipe, FormsModule, TableModule, ButtonModule, DropdownModule, InputNumberModule, InputTextModule, StatusBadgeComponent, FcfaPipe, UsdtPipe],
  template: `
  <h1>Taux de change</h1><p class="sub">Source : Frankfurter (taux combiné USD/XOF), avec 1 USDT ≈ 1 USD. Taux de référence, pas une cotation temps réel.</p>
  @if (active(); as a) {
    <div class="panel"><div class="row">
      <div><div class="sub" style="margin:0">Taux actif</div><strong class="mono" style="font-size:24px">{{ a.value }} XOF</strong>
        <div class="sub" style="margin:0">{{ a.type === 'MANUAL' ? 'Override manuel : ' + a.reason : 'Observé le ' + (a.observedAt | date:'dd/MM/yyyy') }}</div></div>
      @if (canEdit()) {
        <p-button label="Récupérer maintenant" icon="pi pi-refresh" [outlined]="true" (onClick)="refresh()" />
        @if (a.type === 'MANUAL') { <p-button label="Revenir au taux automatique" severity="secondary" (onClick)="restore()" /> }
      }
    </div></div>
  }
  @if (canEdit()) {
    <div class="panel"><h3>Appliquer un taux manuel</h3>
      <div class="banner warn">Les transactions déjà créées gardent leur taux figé. Le taux automatique d’origine est conservé.</div>
      <div class="row">
        <div class="field"><label>Taux XOF pour 1 USD</label><p-inputNumber [(ngModel)]="ov" [minFractionDigits]="2" [maxFractionDigits]="4" [min]="1" /></div>
        <div class="field" style="flex:1"><label>Motif obligatoire (10 caractères min.)</label><input pInputText [(ngModel)]="reason" /></div>
        <p-button label="Appliquer" [disabled]="!ov || ov <= 0 || reason.trim().length < 10" (onClick)="override()" />
      </div></div>
  }
  <div class="panel"><h3>Simulateur d’invariant</h3>
    <div class="row">
      <div class="field"><label>Sens</label><p-dropdown [options]="dirs" [(ngModel)]="dir" optionLabel="l" optionValue="v" /></div>
      <div class="field"><label>Montant brut (FCFA, {{ min }} à {{ max }})</label><p-inputNumber [(ngModel)]="amount" [min]="0" /></div>
      <div class="field"><label>Taux</label><p-inputNumber [(ngModel)]="simRate" [minFractionDigits]="2" [maxFractionDigits]="4" /></div>
    </div>
    @if (amount < min || amount > max) { <div class="banner bad" style="margin-top:12px">Montant hors plafonds : le serveur refusera cette opération.</div> }
    @else if (simRate > 0) {
      @let q = quote();
      <dl class="kv" style="margin-top:12px">
        <dt>Brut</dt><dd class="mono">{{ q.grossFcfa | fcfa }} ≈ {{ q.grossUsdt | usdt }}</dd>
        @if (dir === 'CRYPTO_TO_MOBILE_MONEY') { <dt>Commission 1 %</dt><dd class="mono">{{ q.commissionFcfa | fcfa }}</dd><dt>Net à verser</dt><dd class="mono">{{ q.netFcfa | fcfa }}</dd>
        } @else { <dt>Commission 1 %</dt><dd class="mono">{{ q.commissionUsdt | usdt }}</dd><dt>Frais réseau</dt><dd class="mono">{{ q.networkFeeUsdt | usdt }}</dd><dt>Net à transférer</dt><dd class="mono">{{ q.netUsdt | usdt }}</dd> }
      </dl>
      <div class="banner" [class.ok]="q.invariantOk" [class.bad]="!q.invariantOk">Brut = Net + Commission + Frais (en {{ q.invariantCurrency }}) : {{ q.invariantOk ? 'respecté' : 'violé' }}</div>
      @if (dir === 'MOBILE_MONEY_TO_CRYPTO' && q.netUsdt <= 0) { <div class="banner warn">Le montant net est nul ou négatif : les frais réseau dépassent le brut. Le minimum viable est d’environ 617 FCFA avec 1 USDT de frais.</div> }
    }
  </div>
  <div class="panel"><h3>Historique</h3>
    <p-table [value]="rows()" [paginator]="true" [rows]="8">
      <ng-template pTemplate="header"><tr><th>Valeur</th><th>Type</th><th>Source</th><th>Observé le</th><th>Récupéré le</th><th>Actif</th><th>Motif</th></tr></ng-template>
      <ng-template pTemplate="body" let-r><tr><td class="mono">{{ r.value }}</td><td><app-status-badge [status]="r.type === 'AUTO' ? 'ACTIVE' : 'MEDIUM'" /> {{ r.type }}</td><td class="mono">{{ r.source }}</td>
        <td>{{ r.observedAt | date:'dd/MM/yy HH:mm' }}</td><td>{{ r.fetchedAt | date:'dd/MM/yy HH:mm' }}</td><td>{{ r.active ? 'Oui' : '' }}</td><td>{{ r.reason ?? '' }}</td></tr></ng-template>
    </p-table></div>`
})
export class RatesComponent implements OnInit {
  private api = inject(AdminApiService); private auth = inject(AuthService); private notif = inject(NotificationService);
  rows = signal<RateEntry[]>([]);
  active = computed(() => this.rows().find(r => r.active));
  canEdit = (): boolean => this.auth.hasRole('SUPER_ADMIN', 'FINANCE_ADMIN');
  ov: number | null = null; reason = '';
  min = MIN_FCFA; max = MAX_FCFA;
  dirs = [{ l: 'Crypto → Mobile Money', v: 'CRYPTO_TO_MOBILE_MONEY' as Direction }, { l: 'Mobile Money → Crypto', v: 'MOBILE_MONEY_TO_CRYPTO' as Direction }];
  dir: Direction = 'MOBILE_MONEY_TO_CRYPTO'; amount = 25000; simRate = 610;
  quote = () => computeQuote(this.dir, this.amount, this.simRate, 1);
  ngOnInit(): void { this.load(); }
  load(): void { this.api.rates().subscribe(r => { this.rows.set(r); const a = r.find(x => x.active); if (a) this.simRate = a.value; }); }
  refresh(): void { this.api.refreshRate().subscribe(() => { this.notif.success('Taux récupéré depuis Frankfurter.'); this.load(); }); }
  restore(): void { this.api.restoreAutomaticRate().subscribe(() => { this.notif.success('Taux automatique rétabli.'); this.load(); }); }
  override(): void {
    this.api.overrideRate(this.ov as number, this.reason.trim()).subscribe(() => { this.notif.success('Taux manuel appliqué et audité.'); this.ov = null; this.reason = ''; this.load(); });
  }
}
