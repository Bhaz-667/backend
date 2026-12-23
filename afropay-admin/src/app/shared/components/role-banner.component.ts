import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';
import { roleLabel, ROLE_DEFINITIONS, restrictionsFor } from '../../core/rbac';

@Component({
  selector: 'app-role-banner',
  standalone: true,
  template: `
  @if (auth.user(); as u) {
    <div class="role-banner">
      <div class="role-banner-inner">
        <span class="role-label">Rôle actif</span>
        <div class="role-chips">
          @for (r of roles(); track r) {
            <span class="role-chip" [class]="'role-chip tone-' + tone(r)" [title]="summary(r)">
              {{ label(r) }}
            </span>
          }
        </div>
        <span class="role-separator" aria-hidden="true">·</span>
        <span class="role-scope">{{ scope() }}</span>
      </div>
    </div>
  }`
})
export class RoleBannerComponent {
  auth = inject(AuthService);

  roles = computed(() => this.auth.user()?.roles ?? []);
  scope = computed(() => restrictionsFor(this.roles()));

  label(role: string): string {
    return roleLabel(role);
  }

  summary(role: string): string {
    return role in ROLE_DEFINITIONS
      ? ROLE_DEFINITIONS[role as keyof typeof ROLE_DEFINITIONS].summary
      : role;
  }

  tone(role: string): string {
    return role in ROLE_DEFINITIONS
      ? ROLE_DEFINITIONS[role as keyof typeof ROLE_DEFINITIONS].tone
      : 'slate';
  }
}
