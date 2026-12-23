import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-status-badge', standalone: true, imports: [],
  template: `<span class="status" [class]="'status ' + tone()">{{ label() }}</span>`
})
export class StatusBadgeComponent {
  status = input.required<string>();

  label = computed(() => this.status().replace(/_/g, ' '));

  tone = computed<'ok' | 'warn' | 'critical' | 'info' | 'neutral'>(() => {
    const s = this.status().toUpperCase();
    if (['COMPLETED', 'RESOLVED', 'ACTIVE', 'AVAILABLE', 'FRESH', 'EXECUTED', 'SUCCEEDED', 'AUTHENTICATED', 'NORMAL', 'OK'].includes(s)) return 'ok';
    if (['FAILED', 'REJECTED', 'HIGH', 'UNAVAILABLE', 'CRITICAL', 'SUSPENDED', 'EXPIRED', 'CANCELLED'].includes(s)) return 'critical';
    if (['PENDING', 'REFUNDED', 'REQUESTED', 'UNDER_REVIEW', 'MEDIUM', 'OPEN', 'STALE', 'CREATED', 'TOTP_REQUIRED', 'ENROLLMENT_REQUIRED', 'WARN', 'WARNING', 'LOW'].includes(s)) return 'warn';
    if (['INFO', 'IN_PROGRESS', 'WAITING_CUSTOMER'].includes(s)) return 'info';
    return 'neutral';
  });
}
