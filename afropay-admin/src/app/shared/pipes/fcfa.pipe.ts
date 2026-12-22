import { Pipe, PipeTransform } from '@angular/core';

/** 24750 -> "24 750 FCFA" (entiers, espace comme séparateur de milliers). */
@Pipe({ name: 'fcfa', standalone: true })
export class FcfaPipe implements PipeTransform {
  transform(v: number | null | undefined): string {
    if (v === null || v === undefined) return '—';
    return Math.round(v).toLocaleString('fr-FR').replace(/[\u202f\u00a0]/g, ' ') + ' FCFA';
  }
}
