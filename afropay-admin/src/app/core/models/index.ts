export type Role = 'SUPER_ADMIN' | 'FINANCE_ADMIN' | 'OPS_AGENT' | 'SUPPORT_AGENT' | 'AUDITOR';
export type Direction = 'CRYPTO_TO_MOBILE_MONEY' | 'MOBILE_MONEY_TO_CRYPTO';
export type CryptoNetwork = 'USDT_TRC20' | 'USDT_BEP20';
export type Operator = 'MIXX_BY_YAS' | 'MOOV_AFRICA';
export type TxStatus =
  | 'PENDING' | 'AWAITING_DEPOSIT' | 'DEPOSIT_DETECTED' | 'DEPOSIT_CONFIRMED' | 'PAYMENT_PROCESSING'
  | 'AWAITING_MOBILE_MONEY_PAYMENT' | 'MOBILE_MONEY_PAYMENT_DETECTED' | 'MOBILE_MONEY_PAYMENT_CONFIRMED'
  | 'CRYPTO_PAYOUT_PROCESSING' | 'COMPLETED' | 'FAILED' | 'EXPIRED' | 'CANCELLED' | 'REFUNDED';

export interface AdminUser { id: string; email: string; displayName: string; role: Role; }
export interface LoginRequest { email: string; password: string; totpCode?: string; }
export interface LoginResponse { requiresTotp?: boolean; accessToken?: string; refreshToken?: string; user?: AdminUser; }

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
