import { Direction, Transaction } from './index';

export const COMMISSION_RATE = 0.01;
export const MIN_FCFA = 100;
export const MAX_FCFA = 200000;
export const round6 = (n: number): number => Math.round(n * 1e6) / 1e6;

export interface Quote {
  direction: Direction; grossFcfa: number; grossUsdt: number;
  commissionFcfa: number; commissionUsdt: number; networkFeeUsdt: number;
  netFcfa: number; netUsdt: number;
  /** Devise dans laquelle l'invariant est vérifié (jamais de somme XOF + USDT). */
  invariantCurrency: 'XOF' | 'USDT'; invariantOk: boolean;
}

/** Miroir indicatif des règles back-end : le serveur reste l'autorité. */
export function computeQuote(direction: Direction, grossFcfa: number, rate: number, feeUsdt = 1): Quote {
  const grossUsdt = round6(grossFcfa / rate);
  if (direction === 'CRYPTO_TO_MOBILE_MONEY') {
    const commissionFcfa = Math.round(grossFcfa * COMMISSION_RATE);
    const netFcfa = grossFcfa - commissionFcfa;
    return { direction, grossFcfa, grossUsdt, commissionFcfa, commissionUsdt: round6(commissionFcfa / rate),
      networkFeeUsdt: 0, netFcfa, netUsdt: 0, invariantCurrency: 'XOF', invariantOk: grossFcfa === netFcfa + commissionFcfa };
  }
  const commissionUsdt = round6(grossUsdt * COMMISSION_RATE);
  const netUsdt = round6(grossUsdt - commissionUsdt - feeUsdt);
  return { direction, grossFcfa, grossUsdt, commissionFcfa: Math.round(grossFcfa * COMMISSION_RATE), commissionUsdt,
    networkFeeUsdt: feeUsdt, netFcfa: 0, netUsdt, invariantCurrency: 'USDT',
    invariantOk: Math.abs(grossUsdt - (netUsdt + commissionUsdt + feeUsdt)) < 1e-6 };
}

export function checkInvariant(t: Transaction): boolean {
  if (t.direction === 'CRYPTO_TO_MOBILE_MONEY') return t.grossFcfa === t.netFcfa + t.commissionFcfa;
  return Math.abs(t.grossUsdt - (t.netUsdt + t.commissionUsdt + t.networkFeeUsdt)) < 1e-6;
}
