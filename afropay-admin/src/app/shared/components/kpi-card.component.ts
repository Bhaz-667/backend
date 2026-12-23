import { Component, input } from '@angular/core';

@Component({
  selector: 'app-kpi-card',
  standalone: true,
  template: `
  <div class="kpi-card" [class.alert]="alert()">
    <span class="kpi-label"><span class="kpi-dot" aria-hidden="true"></span>{{ label() }}</span>
    <strong class="kpi-value">{{ value() }}</strong>
    @if (hint()) { <small class="kpi-hint">{{ hint() }}</small> }
  </div>`
})
export class KpiCardComponent {
  label = input.required<string>();
  value = input.required<string>();
  hint = input<string>('');
  alert = input(false);
}
