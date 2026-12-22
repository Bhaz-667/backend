import { Pipe, PipeTransform } from '@angular/core';

/** 40.573771 -> "40,573771 USDT". Décimales min 2, max 6 (défaut). */
@Pipe({ name: 'usdt', standalone: true })
export class UsdtPipe implements PipeTransform {
  transform(v: number | null | undefined, maxDecimals = 6): string {
    if (v === null || v === undefined) return '—';
    return v.toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: maxDecimals }).replace(/[\u202f\u00a0]/g, ' ') + ' USDT';
  }
}
