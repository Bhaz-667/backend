import { Component, input } from '@angular/core';

@Component({
  selector: 'app-kpi-card', standalone: true,
  template: `<div class="k" [class.alert]="alert()"><span class="l">{{ label() }}</span><strong class="mono">{{ value() }}</strong>@if (hint()) {<small>{{ hint() }}</small>}</div>`,
  styles: [`.k{background:#fff;border:1px solid var(--line);border-left:4px solid var(--indigo);border-radius:10px;padding:14px;display:flex;flex-direction:column;gap:4px}
  .k.alert{border-left-color:var(--bad)}.l{color:var(--muted);font-size:12px}strong{font-size:20px;color:var(--navy)}small{color:var(--muted)}`]
})
export class KpiCardComponent {
  label = input.required<string>();
  value = input.required<string>();
  hint = input<string>('');
  alert = input(false);
}
