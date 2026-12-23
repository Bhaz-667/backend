/** Rôles réels du back-office (enum AdminRole côté Spring). */
export type Role = 'SUPER_ADMIN' | 'FINANCE_OPERATOR' | 'COMPLIANCE_OFFICER' | 'SUPPORT_READ_ONLY';

export const ALL_ROLES: Role[] = ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY'];

export type Direction = 'CRYPTO_TO_MOBILE_MONEY' | 'MOBILE_MONEY_TO_CRYPTO';
export type CryptoNetwork = 'USDT_TRC20' | 'USDT_BEP20';
export type Operator = 'MIXX_BY_YAS' | 'MOOV_AFRICA' | 'MTN_MOMO' | 'ORANGE_MONEY' | 'WAVE';
export type TxStatus =
  | 'PENDING' | 'AWAITING_DEPOSIT' | 'DEPOSIT_DETECTED' | 'DEPOSIT_CONFIRMED' | 'PAYMENT_PROCESSING'
  | 'AWAITING_MOBILE_MONEY_PAYMENT' | 'MOBILE_MONEY_PAYMENT_DETECTED' | 'MOBILE_MONEY_PAYMENT_CONFIRMED'
  | 'CRYPTO_PAYOUT_PROCESSING' | 'COMPLETED' | 'FAILED' | 'EXPIRED' | 'CANCELLED' | 'REFUNDED';

export const TX_STATUSES: TxStatus[] = [
  'PENDING', 'AWAITING_DEPOSIT', 'DEPOSIT_DETECTED', 'DEPOSIT_CONFIRMED', 'PAYMENT_PROCESSING',
  'AWAITING_MOBILE_MONEY_PAYMENT', 'MOBILE_MONEY_PAYMENT_DETECTED', 'MOBILE_MONEY_PAYMENT_CONFIRMED',
  'CRYPTO_PAYOUT_PROCESSING', 'COMPLETED', 'FAILED', 'EXPIRED', 'CANCELLED', 'REFUNDED'
];

// ---------------------------------------------------------------------------
// Authentification back-office
// ---------------------------------------------------------------------------

export interface AdminUser {
  id: string;
  email: string;
  fullName: string;
  roles: string[];
  totpEnrolled?: boolean;
  lastLoginAt?: string;
}

export interface LoginRequest { email: string; password: string; totpCode?: string; }

export interface TokenResponse {
  tokenType?: string;
  accessToken: string;
  accessTokenExpiresAt?: string;
  refreshToken: string;
  refreshTokenExpiresAt?: string;
}

export type LoginStatus = 'AUTHENTICATED' | 'TOTP_REQUIRED' | 'ENROLLMENT_REQUIRED';

export interface LoginResponse {
  status: LoginStatus;
  tokens?: TokenResponse;
  enrollmentToken?: string;
  enrollmentTokenExpiresAt?: string;
}

export interface TotpEnrollmentResponse { secret: string; otpAuthUri: string; }

// ---------------------------------------------------------------------------
// Pagination & erreurs
// ---------------------------------------------------------------------------

export interface AdminPage<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiErrorResponse {
  timestamp?: string;
  status?: number;
  error?: string;
  errorCode?: string;
  message?: string;
  path?: string;
  fieldErrors?: { field: string; rejectedValue?: string; message: string }[];
}

// ---------------------------------------------------------------------------
// Dashboard
// ---------------------------------------------------------------------------

export interface WindowTotals {
  window: string;
  totalCollectedXof?: number;
  totalPaidOutXof?: number;
  totalCollectedUsdt?: number;
  totalPaidOutUsdt?: number;
  commissionXof?: number;
  commissionUsdt?: number;
}

export interface RateHealthView {
  freshness: 'FRESH' | 'STALE' | 'UNAVAILABLE';
  fetchedAt?: string;
  ageDays?: number;
  maxAgeDays: number;
}

export interface HealthView {
  coinPayments: 'AVAILABLE' | 'UNAVAILABLE';
  payDunya: 'AVAILABLE' | 'UNAVAILABLE';
  exchangeRate: RateHealthView;
  criticalLiquidityAlert: boolean;
}

export interface DashboardSummary {
  asOf: string;
  windows: WindowTotals[];
  countsByStatus: Record<string, number>;
  manualReviewCount: number;
  pendingRefundCount: number;
  health: HealthView;
}

export interface DailyPoint {
  day: string;
  collectedXof?: number;
  paidOutXof?: number;
  collectedUsdt?: number;
  paidOutUsdt?: number;
  commissionXof?: number;
  commissionUsdt?: number;
}

export interface VolumeSeries {
  from: string;
  to: string;
  groupBy: string;
  points: DailyPoint[];
}

export interface ProviderStateView {
  provider: string;
  state: 'AVAILABLE' | 'UNAVAILABLE';
  message?: string;
}

export interface LiquidityView {
  currency: string;
  status: string;
  criticalAlert: boolean;
  balance?: number;
  commitments?: number;
  safetyThreshold?: number;
  shortfall?: number;
  headroom?: number;
}

export interface NetworkLiquidityView {
  network: string;
  liquidity: LiquidityView;
}

export interface ProviderBalances {
  asOf: string;
  coinPayments: ProviderStateView;
  payDunya: ProviderStateView;
  usdtNetworks: NetworkLiquidityView[];
  usdtGlobal: LiquidityView;
  xof: LiquidityView;
  criticalAlert: boolean;
}

export interface ExchangeRateResponse {
  baseCurrency: string;
  quoteCurrency: string;
  rate: number;
  effectiveFrom?: string;
}

// ---------------------------------------------------------------------------
// Transactions back-office
// ---------------------------------------------------------------------------

export type RefundState = 'NOT_APPLICABLE' | 'PENDING' | 'EXECUTED';

export interface TransactionSummary {
  reference: string;
  direction: Direction;
  status: TxStatus;
  networkCode?: string;
  operator?: string;
  amountFcfa?: number;
  amountUsdt?: number;
  maskedPhone?: string;
  manualReview: boolean;
  refundState?: RefundState;
  refundExecuted?: boolean;
  refundExecutedAt?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface TransactionDetail {
  reference: string;
  direction: Direction;
  status: TxStatus;
  networkCode?: string;
  operator?: string;
  amountFcfa?: number;
  amountUsdt?: number;
  phone?: string;
  receptionAddress?: string;
  depositAddress?: string;
  onChainTxHash?: string;
  payoutProviderReference?: string;
  payoutAttemptMarkerSet?: boolean;
  cryptoPayoutAttemptedAt?: string;
  payoutRequestedAt?: string;
  failureReason?: string;
  manualReview: boolean;
  refundState?: RefundState;
  refundExecuted?: boolean;
  refundExecutedAt?: string;
  refundProofReference?: string;
  refundExecutedBy?: string;
  availableActions?: string[];
  createdAt: string;
  updatedAt?: string;
}

export interface TransactionSearchFilters {
  reference?: string;
  direction?: Direction;
  status?: TxStatus;
  cryptoNetworkCode?: string;
  operator?: string;
  from?: string;
  to?: string;
  phone?: string;
  txHash?: string;
  providerReference?: string;
}

export interface StatusHistoryEntry {
  at: string;
  action: string;
  adminEmail?: string;
  fromStatus?: string;
  toStatus?: string;
  reason?: string;
  correlationId?: string;
}

export interface TransactionLedgerEntry {
  id: string;
  entryType: string;
  account: string;
  currency: 'XOF' | 'USDT' | string;
  amount: number;
  description?: string;
  createdAt: string;
}

export interface TransactionLedger {
  entries: TransactionLedgerEntry[];
  openRefundPayableCurrency?: string;
  openRefundPayableAmount?: number;
}

export interface WebhookLog {
  id: string;
  source: string;
  status: string;
  receivedAt: string;
  rawPayload?: string;
}

export interface NoteResponse {
  auditLogId: string;
  createdAt: string;
  authorEmail: string;
  note: string;
}

export interface AdminTransactionActionResponse {
  reference: string;
  previousStatus?: TxStatus;
  status: TxStatus;
  replayed: boolean;
  refundState?: RefundState;
  refundExecuted?: boolean;
  refundExecutedAt?: string;
  auditLogId?: string;
  correlationId?: string;
}

export interface ForceCompleteRequest {
  reason: string;
  payoutProviderReference: string;
  onChainTxHash?: string;
}

export interface ForceRefundRequest {
  reason: string;
  confirmNothingSent: boolean;
}

export interface MarkRefundExecutedRequest {
  reason: string;
  proofType: 'MOBILE_MONEY_TRANSFER' | 'ON_CHAIN_TRANSFER';
  proofReference: string;
  operator?: Operator;
  network?: CryptoNetwork;
}

// ---------------------------------------------------------------------------
// Configuration
// ---------------------------------------------------------------------------

export interface ConfigParameter {
  key: string;
  value?: string;
  type: 'INTEGER' | 'DECIMAL' | 'BOOLEAN' | string;
  min?: number;
  max?: number;
  unit?: string;
  description?: string;
  updatedAt?: string;
}

export interface ConfigChange {
  id: string;
  key: string;
  oldValue?: string;
  newValue?: string;
  adminId?: string;
  reason?: string;
  changedAt: string;
}

// ---------------------------------------------------------------------------
// Comptes administrateurs
// ---------------------------------------------------------------------------

export type AdminStatus = 'ACTIVE' | 'SUSPENDED';

export interface AdminUserResponse {
  id: string;
  email: string;
  fullName: string;
  roles: Role[];
  status: AdminStatus;
  totpEnrolled: boolean;
  lastLoginAt?: string;
  lockedUntil?: string;
  createdAt?: string;
}

export interface CreateAdminRequest {
  email: string;
  fullName: string;
  initialPassword: string;
  roles: Role[];
}

// ---------------------------------------------------------------------------
// Simulateur Mobile Money (profil back-end mock-mm)
// ---------------------------------------------------------------------------

export interface MockCollection {
  token: string;
  reference: string;
  amountFcfa: number;
  payerPhoneNumber?: string;
  operator?: string;
  status: 'PENDING' | 'COMPLETED' | 'FAILED' | 'UNKNOWN';
}

export interface MockPayout {
  token: string;
  reference: string;
  amountFcfa: number;
  phoneNumber?: string;
  operator?: string;
  status: 'CREATED' | 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'UNKNOWN';
}

export interface MockMobileMoneyState {
  collections: MockCollection[];
  payouts: MockPayout[];
}

// ---------------------------------------------------------------------------
// Anciens modèles conservés pour les écrans masqués (fichiers non routés)
// ---------------------------------------------------------------------------

export interface StatusEvent { status: TxStatus; at: string; actor: string; }
export interface Transaction {
  id: string; reference: string; direction: Direction; status: TxStatus;
  network: CryptoNetwork; operator: Operator; phoneMasked: string;
  grossFcfa: number; grossUsdt: number;
  commissionFcfa: number; commissionUsdt: number;
  networkFeeUsdt: number; netFcfa: number; netUsdt: number;
  rate: number; rateObservedAt: string; createdAt: string;
  depositAddress?: string; receptionAddress?: string; txHash?: string; providerRef?: string;
  manualReview: boolean; failureReason?: string; history: StatusEvent[];
}

export type RefundStatus = 'REQUESTED' | 'UNDER_REVIEW' | 'APPROVED' | 'PROCESSING' | 'COMPLETED' | 'REJECTED' | 'FAILED';
export interface Refund {
  id: string; reference: string; txReference: string; type: 'CRYPTO' | 'MOBILE_MONEY';
  amount: number; currency: 'XOF' | 'USDT'; destination: string; reason: string;
  status: RefundStatus; requestedBy: string; approvedBy?: string; proof?: string; createdAt: string;
}

export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'WAITING_CUSTOMER' | 'RESOLVED' | 'CLOSED';
export interface SupportCase {
  id: string; reference: string; txReference: string;
  category: 'PAIEMENT_RETARDE' | 'DEPOT_NON_DETECTE' | 'PAYOUT_ECHOUE' | 'REMBOURSEMENT' | 'MAUVAISE_DESTINATION' | 'AUTRE';
  priority: 'LOW' | 'MEDIUM' | 'HIGH'; status: TicketStatus; assignee?: string;
  description: string; notes: string[]; createdAt: string;
}

export interface RateEntry {
  id: string; value: number; source: string; observedAt: string; fetchedAt: string;
  type: 'AUTO' | 'MANUAL'; active: boolean; reason?: string; admin?: string;
}
export interface LedgerEntry {
  id: string; txReference: string; account: string; side: 'DEBIT' | 'CREDIT';
  amount: number; currency: 'XOF' | 'USDT'; at: string;
}
export interface Channel {
  code: string; kind: 'NETWORK' | 'OPERATOR'; label: string;
  depositsEnabled: boolean; withdrawalsEnabled: boolean; confirmations?: number;
}
export interface ConfigParam { key: string; value: string; }
export interface BlacklistEntry {
  id: string; type: 'WALLET_ADDRESS' | 'PHONE_NUMBER' | 'IP_ADDRESS'; value: string;
  severity: 'LOW' | 'MEDIUM' | 'HIGH'; reason: string; active: boolean;
}
export interface AuditLog { id: string; at: string; admin: string; action: string; entity: string; outcome: 'SUCCESS' | 'DENIED' | 'FAILURE'; reason?: string; ip: string; }
