import { Component, inject } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { AuthService } from '../../core/services/auth.service';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-topbar', standalone: true, imports: [ButtonModule, TagModule],
  template: `
  <div class="bar">
    @if (mock) { <p-tag severity="warning" value="Mode démo : données fictives" /> } @else { <span></span> }
    <div class="who">
      <div><strong>{{ auth.user()?.displayName }}</strong><small class="mono">{{ auth.user()?.role }}</small></div>
      <p-button icon="pi pi-sign-out" label="Se déconnecter" [text]="true" size="small" (onClick)="auth.logout()" />
    </div>
  </div>`,
  styles: [`.bar{display:flex;justify-content:space-between;align-items:center;padding:10px 24px;background:#fff;border-bottom:1px solid var(--line)}
  .who{display:flex;gap:12px;align-items:center}.who div{display:flex;flex-direction:column;text-align:right}small{color:var(--muted)}`]
})
export class TopbarComponent { auth = inject(AuthService); mock = environment.useMock; }
