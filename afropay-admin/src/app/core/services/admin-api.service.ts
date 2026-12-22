import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, delay } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuditLog, BlacklistEntry, Channel, ConfigParam, LedgerEntry, RateEntry, Refund, SupportCase, TicketStatus, Transaction } from '../models';
import { AuthService } from './auth.service';
import { MockDataService } from './mock-data.service';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private http = inject(HttpClient);
  private m = inject(MockDataService);
  private auth = inject(AuthService);
  private base = `${environment.apiBaseUrl}/admin`;
  private me = (): string => this.auth.user()?.email ?? 'unknown';

  private run<T>(real: () => Observable<T>, mock: () => T): Observable<T> {
    return environment.useMock ? of(mock()).pipe(delay(250)) : real();
  }

  transactions(): Observable<Transaction[]> {
    return this.run(() => this.http.get<Transaction[]>(`${this.base}/transactions`), () => this.m.transactions.map(t => ({ ...t })));
  }
  reconcile(ref: string, reason: string): Observable<Transaction> {
    return this.run(() => this.http.post<Transaction>(`${this.base}/transactions/${ref}/reconcile`, { reason }), () => {
      const t = this.m.transactions.find(x => x.reference === ref)!;
      t.manualReview = false; this.m.log(this.me(), 'RECONCILE', ref, reason); return { ...t };
    });
  }

  refunds(): Observable<Refund[]> {
    return this.run(() => this.http.get<Refund[]>(`${this.base}/refunds`), () => this.m.refunds.map(r => ({ ...r })));
  }
  refundAction(id: string, action: 'approve' | 'reject' | 'execute', body: { reason?: string; proof?: string }): Observable<Refund> {
    return this.run(() => this.http.post<Refund>(`${this.base}/refunds/${id}/${action}`, body), () => {
      const r = this.m.refunds.find(x => x.id === id)!;
      if (action === 'approve') { r.status = 'APPROVED'; r.approvedBy = this.me(); }
      if (action === 'reject') r.status = 'REJECTED';
      if (action === 'execute') { r.status = 'COMPLETED'; r.proof = body.proof; }
      this.m.log(this.me(), action.toUpperCase() + '_REFUND', r.reference, body.reason ?? body.proof); return { ...r };
    });
  }

  supportCases(): Observable<SupportCase[]> {
    return this.run(() => this.http.get<SupportCase[]>(`${this.base}/support-cases`), () => this.m.tickets.map(t => ({ ...t, notes: [...t.notes] })));
  }
  updateCase(id: string, patch: { status?: TicketStatus; note?: string }): Observable<SupportCase> {
    return this.run(() => this.http.patch<SupportCase>(`${this.base}/support-cases/${id}`, patch), () => {
      const t = this.m.tickets.find(x => x.id === id)!;
      if (patch.status) t.status = patch.status;
      if (patch.note) t.notes.push(`${this.me()} : ${patch.note}`);
      t.assignee = t.assignee ?? this.me(); this.m.log(this.me(), 'UPDATE_SUPPORT_CASE', t.reference); return { ...t, notes: [...t.notes] };
    });
  }

  rates(): Observable<RateEntry[]> {
    return this.run(() => this.http.get<RateEntry[]>(`${this.base}/exchange-rates`), () => this.m.rates.map(r => ({ ...r })));
  }
  refreshRate(): Observable<RateEntry> {
    return this.run(() => this.http.post<RateEntry>(`${this.base}/exchange-rates/refresh`, {}), () => {
      const n: RateEntry = { id: 'x' + Date.now(), value: 610.31, source: 'FRANKFURTER_BLENDED', observedAt: new Date().toISOString(), fetchedAt: new Date().toISOString(), type: 'AUTO', active: true };
      this.m.rates.forEach(r => (r.active = false)); this.m.rates.unshift(n); this.m.rate = n.value; this.m.log(this.me(), 'REFRESH_RATE', 'USD/XOF'); return n;
    });
  }
  overrideRate(value: number, reason: string): Observable<RateEntry> {
    return this.run(() => this.http.post<RateEntry>(`${this.base}/exchange-rates/override`, { value, reason }), () => {
      const n: RateEntry = { id: 'x' + Date.now(), value, source: 'MANUAL_OVERRIDE', observedAt: new Date().toISOString(), fetchedAt: new Date().toISOString(), type: 'MANUAL', active: true, reason, admin: this.me() };
      this.m.rates.forEach(r => (r.active = false)); this.m.rates.unshift(n); this.m.rate = value; this.m.log(this.me(), 'OVERRIDE_RATE', 'USD/XOF', reason); return n;
    });
  }
  restoreAutomaticRate(): Observable<RateEntry[]> {
    return this.run(() => this.http.post<RateEntry[]>(`${this.base}/exchange-rates/restore-automatic`, {}), () => {
      this.m.rates.forEach(r => (r.active = false));
      const a = this.m.rates.find(r => r.type === 'AUTO')!; a.active = true; this.m.rate = a.value; this.m.log(this.me(), 'RESTORE_AUTOMATIC_RATE', 'USD/XOF');
      return this.m.rates.map(r => ({ ...r }));
    });
  }

  ledger(): Observable<LedgerEntry[]> {
    return this.run(() => this.http.get<LedgerEntry[]>(`${this.base}/ledger`), () => this.m.ledger);
  }

  channels(): Observable<Channel[]> {
    return this.run(() => this.http.get<Channel[]>(`${this.base}/networks`), () => this.m.channels.map(c => ({ ...c })));
  }
  updateChannel(c: Channel): Observable<Channel> {
    return this.run(() => this.http.patch<Channel>(`${this.base}/networks/${c.code}`, c), () => {
      Object.assign(this.m.channels.find(x => x.code === c.code)!, c); this.m.log(this.me(), 'UPDATE_CHANNEL', c.code); return { ...c };
    });
  }
  params(): Observable<ConfigParam[]> {
    return this.run(() => this.http.get<ConfigParam[]>(`${this.base}/config`), () => this.m.params.map(p => ({ ...p })));
  }
  updateParam(key: string, value: string): Observable<ConfigParam> {
    return this.run(() => this.http.patch<ConfigParam>(`${this.base}/config/${key}`, { value }), () => {
      this.m.params.find(p => p.key === key)!.value = value; this.m.log(this.me(), 'UPDATE_CONFIG', key); return { key, value };
    });
  }
  blacklist(): Observable<BlacklistEntry[]> {
    return this.run(() => this.http.get<BlacklistEntry[]>(`${this.base}/blacklist`), () => this.m.blacklist.map(b => ({ ...b })));
  }
  addBlacklist(e: Omit<BlacklistEntry, 'id' | 'active'>): Observable<BlacklistEntry> {
    return this.run(() => this.http.post<BlacklistEntry>(`${this.base}/blacklist`, e), () => {
      const n: BlacklistEntry = { ...e, id: 'b' + Date.now(), active: true }; this.m.blacklist.unshift(n); this.m.log(this.me(), 'ADD_BLACKLIST', e.type, e.reason); return n;
    });
  }
  deactivateBlacklist(id: string): Observable<BlacklistEntry> {
    return this.run(() => this.http.patch<BlacklistEntry>(`${this.base}/blacklist/${id}`, { active: false }), () => {
      const b = this.m.blacklist.find(x => x.id === id)!; b.active = false; this.m.log(this.me(), 'DEACTIVATE_BLACKLIST', id); return { ...b };
    });
  }
  auditLogs(): Observable<AuditLog[]> {
    return this.run(() => this.http.get<AuditLog[]>(`${this.base}/audit-logs`), () => this.m.audit.map(a => ({ ...a })));
  }
}
