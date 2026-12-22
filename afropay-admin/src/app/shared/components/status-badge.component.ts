import { Component, computed, input } from '@angular/core';
import { TagModule } from 'primeng/tag';

@Component({
  selector: 'app-status-badge', standalone: true, imports: [TagModule],
  template: `<p-tag [value]="label()" [severity]="severity()" styleClass="mono" />`
})
export class StatusBadgeComponent {
  status = input.required<string>();
  label = computed(() => this.status().replace(/_/g, ' '));
  severity = computed<'success' | 'info' | 'warning' | 'danger' | 'secondary'>(() => {
    const s = this.status();
    if (['COMPLETED', 'RESOLVED', 'ACTIVE'].includes(s)) return 'success';
    if (['FAILED', 'REJECTED', 'HIGH'].includes(s)) return 'danger';
    if (['REFUNDED', 'REQUESTED', 'UNDER_REVIEW', 'MEDIUM', 'OPEN'].includes(s)) return 'warning';
    if (['EXPIRED', 'CANCELLED', 'CLOSED', 'LOW'].includes(s)) return 'secondary';
    return 'info';
  });
}
