import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AdminPage,
  AdminTransactionActionResponse,
  AdminUserResponse,
  ConfigChange,
  ConfigParameter,
  CreateAdminRequest,
  DashboardSummary,
  ExchangeRateResponse,
  ForceCompleteRequest,
  ForceRefundRequest,
  MarkRefundExecutedRequest,
  MockMobileMoneyState,
  NoteResponse,
  ProviderBalances,
  Role,
  StatusHistoryEntry,
  TransactionDetail,
  TransactionLedger,
  TransactionSearchFilters,
  TransactionSummary,
  VolumeSeries,
  WebhookLog
} from '../models';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private http = inject(HttpClient);
  private adminBase = `${environment.apiBaseUrl}/admin`;
  private apiBase = environment.apiBaseUrl;

  // -------------------------------------------------------------------------
  // Dashboard
  // -------------------------------------------------------------------------

  dashboardSummary(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.adminBase}/dashboard/summary`);
  }

  dashboardVolumes(from?: string, to?: string): Observable<VolumeSeries> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<VolumeSeries>(`${this.adminBase}/dashboard/volumes`, { params });
  }

  dashboardBalances(): Observable<ProviderBalances> {
    return this.http.get<ProviderBalances>(`${this.adminBase}/dashboard/balances`);
  }

  currentExchangeRate(base = 'USDT', quote = 'XOF'): Observable<ExchangeRateResponse> {
    const params = new HttpParams().set('base', base).set('quote', quote);
    return this.http.get<ExchangeRateResponse>(`${this.apiBase}/exchange-rates/current`, { params });
  }

  // -------------------------------------------------------------------------
  // Transactions
  // -------------------------------------------------------------------------

  searchTransactions(filters: TransactionSearchFilters, page = 0, size = 20): Observable<AdminPage<TransactionSummary>> {
    let params = new HttpParams().set('page', page).set('size', size);
    const values: Record<string, string | undefined> = {
      reference: filters.reference?.trim() || undefined,
      direction: filters.direction || undefined,
      status: filters.status || undefined,
      cryptoNetworkCode: filters.cryptoNetworkCode || undefined,
      operator: filters.operator || undefined,
      from: filters.from || undefined,
      to: filters.to || undefined,
      phone: filters.phone?.trim() || undefined,
      txHash: filters.txHash?.trim() || undefined,
      providerReference: filters.providerReference?.trim() || undefined
    };
    for (const [key, value] of Object.entries(values)) {
      if (value !== undefined && value !== '') params = params.set(key, value);
    }
    return this.http.get<AdminPage<TransactionSummary>>(`${this.adminBase}/transactions`, { params });
  }

  getTransaction(reference: string): Observable<TransactionDetail> {
    return this.http.get<TransactionDetail>(`${this.adminBase}/transactions/${encodeURIComponent(reference)}`);
  }

  transactionStatusHistory(reference: string): Observable<StatusHistoryEntry[]> {
    return this.http.get<StatusHistoryEntry[]>(`${this.adminBase}/transactions/${encodeURIComponent(reference)}/status-history`);
  }

  transactionLedger(reference: string): Observable<TransactionLedger> {
    return this.http.get<TransactionLedger>(`${this.adminBase}/transactions/${encodeURIComponent(reference)}/ledger`);
  }

  transactionWebhooks(reference: string): Observable<WebhookLog[]> {
    return this.http.get<WebhookLog[]>(`${this.adminBase}/transactions/${encodeURIComponent(reference)}/webhooks`);
  }

  transactionNotes(reference: string): Observable<NoteResponse[]> {
    return this.http.get<NoteResponse[]>(`${this.adminBase}/transactions/${encodeURIComponent(reference)}/notes`);
  }

  addTransactionNote(reference: string, note: string): Observable<NoteResponse> {
    return this.http.post<NoteResponse>(
      `${this.adminBase}/transactions/${encodeURIComponent(reference)}/notes`,
      { note }
    );
  }

  forceComplete(reference: string, body: ForceCompleteRequest): Observable<AdminTransactionActionResponse> {
    return this.http.post<AdminTransactionActionResponse>(
      `${this.adminBase}/transactions/${encodeURIComponent(reference)}/force-complete`,
      body
    );
  }

  forceRefund(reference: string, body: ForceRefundRequest): Observable<AdminTransactionActionResponse> {
    return this.http.post<AdminTransactionActionResponse>(
      `${this.adminBase}/transactions/${encodeURIComponent(reference)}/force-refund`,
      body
    );
  }

  markRefundExecuted(reference: string, body: MarkRefundExecutedRequest): Observable<AdminTransactionActionResponse> {
    return this.http.post<AdminTransactionActionResponse>(
      `${this.adminBase}/transactions/${encodeURIComponent(reference)}/mark-refund-executed`,
      body
    );
  }

  reconcile(reference: string, reason: string): Observable<AdminTransactionActionResponse> {
    return this.http.post<AdminTransactionActionResponse>(
      `${this.adminBase}/transactions/${encodeURIComponent(reference)}/reconcile`,
      { reason }
    );
  }

  // -------------------------------------------------------------------------
  // Configuration
  // -------------------------------------------------------------------------

  configParams(): Observable<ConfigParameter[]> {
    return this.http.get<ConfigParameter[]>(`${this.adminBase}/config`);
  }

  updateConfig(key: string, value: string, reason: string): Observable<ConfigParameter> {
    return this.http.patch<ConfigParameter>(
      `${this.adminBase}/config/${encodeURIComponent(key)}`,
      { value, reason }
    );
  }

  configHistory(key: string, page = 0, size = 20): Observable<AdminPage<ConfigChange>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<AdminPage<ConfigChange>>(
      `${this.adminBase}/config/${encodeURIComponent(key)}/history`,
      { params }
    );
  }

  // -------------------------------------------------------------------------
  // Comptes administrateurs (SUPER_ADMIN)
  // -------------------------------------------------------------------------

  listAdminUsers(page = 0, size = 20): Observable<AdminPage<AdminUserResponse>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<AdminPage<AdminUserResponse>>(`${this.adminBase}/users`, { params });
  }

  getAdminUser(id: string): Observable<AdminUserResponse> {
    return this.http.get<AdminUserResponse>(`${this.adminBase}/users/${encodeURIComponent(id)}`);
  }

  createAdminUser(request: CreateAdminRequest): Observable<AdminUserResponse> {
    return this.http.post<AdminUserResponse>(`${this.adminBase}/users`, request);
  }

  changeAdminRoles(id: string, roles: Role[], reason: string): Observable<AdminUserResponse> {
    return this.http.put<AdminUserResponse>(
      `${this.adminBase}/users/${encodeURIComponent(id)}/roles`,
      { roles, reason }
    );
  }

  suspendAdminUser(id: string, reason: string): Observable<AdminUserResponse> {
    return this.http.post<AdminUserResponse>(
      `${this.adminBase}/users/${encodeURIComponent(id)}/suspend`,
      { reason }
    );
  }

  reactivateAdminUser(id: string, reason: string): Observable<AdminUserResponse> {
    return this.http.post<AdminUserResponse>(
      `${this.adminBase}/users/${encodeURIComponent(id)}/reactivate`,
      { reason }
    );
  }

  resetAdminTotp(id: string, reason: string): Observable<AdminUserResponse> {
    return this.http.post<AdminUserResponse>(
      `${this.adminBase}/users/${encodeURIComponent(id)}/reset-totp`,
      { reason }
    );
  }

  resetAdminPassword(id: string, newPassword: string, reason: string): Observable<AdminUserResponse> {
    return this.http.post<AdminUserResponse>(
      `${this.adminBase}/users/${encodeURIComponent(id)}/reset-password`,
      { newPassword, reason }
    );
  }

  // -------------------------------------------------------------------------
  // Simulateur Mobile Money (profil back-end mock-mm)
  // -------------------------------------------------------------------------

  mockMobileMoneyState(): Observable<MockMobileMoneyState> {
    return this.http.get<MockMobileMoneyState>(`${this.apiBase}/mock/mobile-money/state`);
  }

  confirmMockCollection(tokenOrRef: string, success: boolean): Observable<Record<string, unknown>> {
    const params = new HttpParams().set('success', success);
    return this.http.post<Record<string, unknown>>(
      `${this.apiBase}/mock/mobile-money/collections/${encodeURIComponent(tokenOrRef)}/confirm`,
      null,
      { params }
    );
  }

  confirmMockPayout(tokenOrRef: string, success: boolean): Observable<Record<string, unknown>> {
    const params = new HttpParams().set('success', success);
    return this.http.post<Record<string, unknown>>(
      `${this.apiBase}/mock/mobile-money/payouts/${encodeURIComponent(tokenOrRef)}/confirm`,
      null,
      { params }
    );
  }
}
