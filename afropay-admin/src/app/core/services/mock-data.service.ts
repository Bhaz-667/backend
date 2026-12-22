import { Injectable } from '@angular/core';
import { AuditLog, BlacklistEntry, Channel, ConfigParam, LedgerEntry, RateEntry, Refund, SupportCase, Transaction, TxStatus, Direction, CryptoNetwork, Operator } from '../models';
import { computeQuote } from '../models/finance';

const ago = (min: number): string => new Date(Date.now() - min * 60000).toISOString();

@Injectable({ providedIn: 'root' })
export class MockDataService {
  rate = 610;
  transactions: Transaction[] = this.buildTx();
  refunds: Refund[] = [
    { id: 'r1', reference: 'RFD-3A91C2', txReference: this.transactions[3].reference, type: 'MOBILE_MONEY', amount: 25000, currency: 'XOF', destination: '+228 90 ** ** 41', reason: 'Payout FCFA échoué après dépôt confirmé', status: 'REQUESTED', requestedBy: 'ops@monexa.tg', createdAt: ago(300) },
    { id: 'r2', reference: 'RFD-7D40E8', txReference: this.transactions[6].reference, type: 'CRYPTO', amount: 40.573771, currency: 'USDT', destination: 'TQn9Y2khDGTsBCmvZ2tXuEKcDQ7K3kPAyd', reason: 'Retrait USDT annulé par le fournisseur', status: 'APPROVED', requestedBy: 'ops@monexa.tg', approvedBy: 'finance@monexa.tg', createdAt: ago(900) },
    { id: 'r3', reference: 'RFD-91B7F0', txReference: this.transactions[9].reference, type: 'MOBILE_MONEY', amount: 5000, currency: 'XOF', destination: '+228 99 ** ** 07', reason: 'Mauvaise destination signalée', status: 'COMPLETED', requestedBy: 'support@monexa.tg', approvedBy: 'finance@monexa.tg', proof: 'PDY-88121', createdAt: ago(3000) }
  ];
  tickets: SupportCase[] = [
    { id: 't1', reference: 'SUP-0001', txReference: this.transactions[1].reference, category: 'DEPOT_NON_DETECTE', priority: 'HIGH', status: 'OPEN', description: 'Le client affirme avoir envoyé les USDT il y a 40 minutes.', notes: [], createdAt: ago(60) },
    { id: 't2', reference: 'SUP-0002', txReference: this.transactions[3].reference, category: 'PAYOUT_ECHOUE', priority: 'MEDIUM', status: 'IN_PROGRESS', assignee: 'support@monexa.tg', description: 'Versement Mobile Money non reçu.', notes: ['Contacté le client, vérification côté opérateur en cours.'], createdAt: ago(500) },
    { id: 't3', reference: 'SUP-0003', txReference: this.transactions[8].reference, category: 'AUTRE', priority: 'LOW', status: 'RESOLVED', description: 'Question sur la commission.', notes: [], createdAt: ago(4000) }
  ];
  rates: RateEntry[] = [0, 1, 2, 3, 4].map(i => ({ id: 'x' + i, value: [610.12, 609.87, 610.4, 611.02, 610.55][i], source: 'FRANKFURTER_BLENDED', observedAt: ago(1440 * i + 400), fetchedAt: ago(1440 * i + 360), type: 'AUTO' as const, active: i === 0 }));
  channels: Channel[] = [
    { code: 'USDT_TRC20', kind: 'NETWORK', label: 'USDT · Tron (TRC20)', depositsEnabled: true, withdrawalsEnabled: true, confirmations: 20 },
    { code: 'USDT_BEP20', kind: 'NETWORK', label: 'USDT · BNB Chain (BEP20)', depositsEnabled: true, withdrawalsEnabled: false, confirmations: 15 },
    { code: 'MIXX_BY_YAS', kind: 'OPERATOR', label: 'Mixx by Yas', depositsEnabled: true, withdrawalsEnabled: true },
    { code: 'MOOV_AFRICA', kind: 'OPERATOR', label: 'Moov Africa', depositsEnabled: true, withdrawalsEnabled: true }
  ];
  params: ConfigParam[] = [
    { key: 'TRANSACTION_MIN_AMOUNT_FCFA', value: '100' }, { key: 'TRANSACTION_MAX_AMOUNT_FCFA', value: '200000' },
    { key: 'COMMISSION_RATE', value: '0.01' }, { key: 'EXCHANGE_RATE_MAX_AGE_DAYS', value: '5' },
    { key: 'NETWORK_FEE_USDT_MOBILE_TO_CRYPTO', value: '1' }
  ];
  blacklist: BlacklistEntry[] = [
    { id: 'b1', type: 'WALLET_ADDRESS', value: 'TXyz9f2KqL8mNp3RsT5vW7xA1bC4dE6gH', severity: 'HIGH', reason: 'Adresse liée à une fraude confirmée', active: true },
    { id: 'b2', type: 'PHONE_NUMBER', value: '+22890000000', severity: 'MEDIUM', reason: 'Tentatives répétées échouées', active: true }
  ];
  audit: AuditLog[] = [
    { id: 'a1', at: ago(20), admin: 'admin@monexa.tg', action: 'LOGIN', entity: 'AdminUser', outcome: 'SUCCESS', ip: '41.207.12.8' },
    { id: 'a2', at: ago(200), admin: 'finance@monexa.tg', action: 'APPROVE_REFUND', entity: 'RFD-7D40E8', outcome: 'SUCCESS', reason: 'Preuve de défaillance fournisseur vérifiée', ip: '41.207.12.9' }
  ];

  get ledger(): LedgerEntry[] {
    const out: LedgerEntry[] = [];
    for (const t of this.transactions.filter(x => x.status === 'COMPLETED')) {
      const e = (account: string, side: 'DEBIT' | 'CREDIT', amount: number, currency: 'XOF' | 'USDT'): void => {
        out.push({ id: `${t.id}-${out.length}`, txReference: t.reference, account, side, amount, currency, at: t.createdAt });
      };
      if (t.direction === 'CRYPTO_TO_MOBILE_MONEY') {
        e('USDT_HOLDING', 'DEBIT', t.grossUsdt, 'USDT'); e('CLIENT_LIABILITY', 'CREDIT', t.grossUsdt, 'USDT');
        e('CLIENT_LIABILITY', 'DEBIT', t.grossFcfa, 'XOF'); e('FCFA_PAYOUT', 'CREDIT', t.netFcfa, 'XOF'); e('COMMISSION_REVENUE', 'CREDIT', t.commissionFcfa, 'XOF');
      } else {
        e('FCFA_COLLECTION', 'DEBIT', t.grossFcfa, 'XOF'); e('CLIENT_LIABILITY', 'CREDIT', t.grossFcfa, 'XOF');
        e('CLIENT_LIABILITY', 'DEBIT', t.grossUsdt, 'USDT'); e('USDT_HOLDING', 'CREDIT', t.netUsdt, 'USDT');
        e('COMMISSION_REVENUE', 'CREDIT', t.commissionUsdt, 'USDT'); e('NETWORK_FEE_EXPENSE', 'CREDIT', t.networkFeeUsdt, 'USDT');
      }
    }
    return out;
  }

  log(admin: string, action: string, entity: string, reason?: string): void {
    this.audit.unshift({ id: 'a' + Date.now(), at: new Date().toISOString(), admin, action, entity, outcome: 'SUCCESS', reason, ip: '127.0.0.1' });
  }

  private buildTx(): Transaction[] {
    const C: Direction = 'CRYPTO_TO_MOBILE_MONEY', M: Direction = 'MOBILE_MONEY_TO_CRYPTO';
    const specs: [Direction, number, TxStatus, CryptoNetwork, Operator, boolean][] = [
      [C, 25000, 'COMPLETED', 'USDT_TRC20', 'MIXX_BY_YAS', false], [C, 60000, 'AWAITING_DEPOSIT', 'USDT_TRC20', 'MOOV_AFRICA', false],
      [M, 25000, 'COMPLETED', 'USDT_BEP20', 'MIXX_BY_YAS', false], [C, 25000, 'PAYMENT_PROCESSING', 'USDT_TRC20', 'MOOV_AFRICA', true],
      [M, 100000, 'CRYPTO_PAYOUT_PROCESSING', 'USDT_TRC20', 'MIXX_BY_YAS', true], [C, 150000, 'COMPLETED', 'USDT_BEP20', 'MOOV_AFRICA', false],
      [M, 25000, 'REFUNDED', 'USDT_TRC20', 'MOOV_AFRICA', false], [C, 12000, 'EXPIRED', 'USDT_TRC20', 'MIXX_BY_YAS', false],
      [M, 200000, 'COMPLETED', 'USDT_TRC20', 'MIXX_BY_YAS', false], [C, 5000, 'REFUNDED', 'USDT_BEP20', 'MOOV_AFRICA', false],
      [M, 8000, 'FAILED', 'USDT_BEP20', 'MOOV_AFRICA', false], [C, 40000, 'DEPOSIT_DETECTED', 'USDT_TRC20', 'MIXX_BY_YAS', false]
    ];
    return specs.map(([dir, gross, status, network, operator, manual], i) => {
      const q = computeQuote(dir, gross, this.rate, 1);
      const code = (0x8f72a1 + i * 7919).toString(36).toUpperCase().slice(0, 8).padEnd(8, 'X');
      const done = status === 'COMPLETED' || status === 'REFUNDED';
      return {
        id: 'tx' + i, reference: 'KAL-' + code, direction: dir, status, network, operator,
        phoneMasked: `+228 9${i % 10} ** ** ${10 + i * 3}`,
        grossFcfa: q.grossFcfa, grossUsdt: q.grossUsdt, commissionFcfa: q.commissionFcfa, commissionUsdt: q.commissionUsdt,
        networkFeeUsdt: q.networkFeeUsdt, netFcfa: q.netFcfa, netUsdt: q.netUsdt, rate: this.rate, rateObservedAt: ago(500),
        createdAt: ago(40 + i * 330),
        depositAddress: dir === C ? 'TQn9Y2khDGTsBCmvZ2tXuEKcDQ7K3kPAy' + i : undefined,
        receptionAddress: dir === M ? '0x71C7656EC7ab88b098defB751B7401B5f6d897' + (10 + i) : undefined,
        txHash: done || status === 'CRYPTO_PAYOUT_PROCESSING' ? '0x' + (i + 1).toString(16).padStart(2, '0').repeat(32) : undefined,
        providerRef: done ? 'PDY-' + (80000 + i) : undefined,
        manualReview: manual, failureReason: status === 'FAILED' ? 'Collecte Mobile Money refusée par l’opérateur' : undefined,
        history: [{ status: 'PENDING', at: ago(45 + i * 330), actor: 'SYSTEM' }, { status, at: ago(40 + i * 330), actor: 'PROVIDER' }]
      } as Transaction;
    });
  }
}
