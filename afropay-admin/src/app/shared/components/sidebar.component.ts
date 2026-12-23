import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { Permission, ROLE_ORDER, roleLabel } from '../../core/rbac';
import { environment } from '../../../environments/environment';

interface NavItem {
  label: string;
  icon: string;
  path: string;
  permission: Permission;
  demoOnly?: boolean;
}

interface NavGroup {
  label: string;
  items: NavItem[];
}

@Component({
  selector: 'app-sidebar', standalone: true, imports: [RouterLink, RouterLinkActive],
  template: `
  <div class="brand">
    <span class="mark" aria-hidden="true">A</span>
    <div><strong>AFROPAY</strong><small>Back-office</small></div>
  </div>

  <nav aria-label="Navigation principale">
    @for (g of groups(); track g.label) {
      <div class="group">
        <span class="group-label">{{ g.label }}</span>
        @for (i of g.items; track i.path) {
          <a [routerLink]="i.path" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: false }">
            <i class="pi" [class]="i.icon"></i><span>{{ i.label }}</span>
          </a>
        }
      </div>
    }
  </nav>

  <div class="side-foot">
    <span>Console admin</span>
    <small>v1.0 · API réelle</small>
  </div>`,
  styles: [`
  :host {
    position: fixed;
    inset: 0 auto 0 0;
    width: var(--sidebar-w);
    z-index: 30;
    display: flex;
    flex-direction: column;
    background: var(--brand);
    color: #e2e8f0;
    padding: 16px 12px 14px;
    overflow-y: auto;
  }
  .brand { display: flex; align-items: center; gap: 10px; padding: 2px 8px 18px; }
  .mark {
    width: 30px; height: 30px; border-radius: 8px;
    display: grid; place-items: center;
    background: rgba(255,255,255,.1);
    border: 1px solid rgba(255,255,255,.14);
    color: #fff; font-weight: 700; font-size: 14px;
  }
  .brand strong { display: block; font-size: 14px; letter-spacing: .06em; color: #fff; }
  .brand small { display: block; font-size: 10px; color: rgba(226,232,240,.58); margin-top: 1px; }
  nav { display: flex; flex-direction: column; gap: 16px; }
  .group { display: flex; flex-direction: column; gap: 2px; }
  .group-label {
    padding: 0 9px 5px;
    color: rgba(203,213,225,.52);
    font-size: 9.5px;
    font-weight: 700;
    letter-spacing: .11em;
    text-transform: uppercase;
  }
  a {
    display: flex; align-items: center; gap: 9px;
    padding: 8px 9px;
    border-radius: 7px;
    color: #cbd5e1;
    text-decoration: none;
    font-size: 12.5px;
    font-weight: 500;
    transition: background-color .15s ease, color .15s ease;
  }
  a i { font-size: 13px; width: 16px; color: rgba(203,213,225,.7); }
  a:hover { background: rgba(255,255,255,.07); color: #fff; }
  a.on { background: rgba(255,255,255,.12); color: #fff; font-weight: 600; }
  a.on i { color: #fff; }
  .side-foot {
    margin-top: auto;
    padding: 14px 8px 0;
    border-top: 1px solid rgba(255,255,255,.09);
    display: flex; flex-direction: column; gap: 1px;
  }
  .side-foot span { font-size: 10.5px; color: rgba(226,232,240,.66); font-weight: 600; }
  .side-foot small { font-size: 10px; color: rgba(226,232,240,.42); }
  @media (max-width: 900px) {
    :host { position: static; width: auto; padding: 10px 12px; }
    .brand { padding: 0 4px 10px; }
    .side-foot { display: none; }
    nav { flex-direction: row; gap: 12px; overflow-x: auto; padding-bottom: 2px; }
    .group { flex-direction: row; align-items: center; gap: 4px; flex: 0 0 auto; }
    .group-label { display: none; }
    a { white-space: nowrap; padding: 8px 10px; }
  }`]
})
export class SidebarComponent {
  private auth = inject(AuthService);

  private readonly allGroups: NavGroup[] = [
    {
      label: 'Supervision',
      items: [
        { label: 'Tableau de bord', icon: 'pi-chart-bar', path: '/dashboard', permission: 'dashboard.read' },
        { label: 'Transactions', icon: 'pi-arrow-right-arrow-left', path: '/transactions', permission: 'transactions.read' }
      ]
    },
    {
      label: 'Administration',
      items: [
        { label: 'Configuration', icon: 'pi-sliders-h', path: '/config', permission: 'config.read' },
        { label: 'Utilisateurs admin', icon: 'pi-users', path: '/users', permission: 'users.manage' }
      ]
    },
    {
      label: 'Outils de test',
      items: [
        {
          label: 'Simulateur Mobile Money', icon: 'pi-mobile', path: '/simulator',
          permission: 'simulator.use', demoOnly: true
        }
      ]
    }
  ];

  groups = computed<NavGroup[]>(() =>
    this.allGroups
      .map(g => ({
        ...g,
        items: g.items.filter(i =>
          (!i.demoOnly || environment.demoMockEnabled) && this.auth.can(i.permission)
        )
      }))
      .filter(g => g.items.length > 0)
  );
}
