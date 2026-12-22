import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { Role } from '../../core/models';
import { AuthService } from '../../core/services/auth.service';

interface NavItem { label: string; icon: string; path: string; roles: Role[]; }
const ALL: Role[] = ['SUPER_ADMIN', 'FINANCE_ADMIN', 'OPS_AGENT', 'SUPPORT_AGENT', 'AUDITOR'];

@Component({
  selector: 'app-sidebar', standalone: true, imports: [RouterLink, RouterLinkActive],
  template: `
  <div class="brand">MONEXA<span>Console d’administration</span></div>
  <nav>@for (i of items(); track i.path) {
    <a [routerLink]="i.path" routerLinkActive="on"><i class="pi" [class]="i.icon"></i>{{ i.label }}</a>
  }</nav>`,
  styles: [`:host{display:block;background:var(--navy);color:#fff;height:100%;padding:18px 12px}
  .brand{font-weight:700;font-size:20px;letter-spacing:.5px;padding:0 10px 18px;display:flex;flex-direction:column}
  .brand span{font-size:11px;font-weight:400;opacity:.6;letter-spacing:0}
  nav{display:flex;flex-direction:column;gap:2px}
  a{color:#cbd5e1;text-decoration:none;padding:10px;border-radius:8px;display:flex;gap:10px;align-items:center}
  a:hover{background:rgba(255,255,255,.08)}a.on{background:var(--blue);color:#fff}`]
})
export class SidebarComponent {
  private auth = inject(AuthService);
  private nav: NavItem[] = [
    { label: 'Tableau de bord', icon: 'pi-chart-bar', path: '/dashboard', roles: ALL },
    { label: 'Transactions', icon: 'pi-arrow-right-arrow-left', path: '/transactions', roles: ALL },
    { label: 'Remboursements', icon: 'pi-replay', path: '/refunds', roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'OPS_AGENT', 'AUDITOR'] },
    { label: 'Support', icon: 'pi-comments', path: '/support', roles: ['SUPER_ADMIN', 'OPS_AGENT', 'SUPPORT_AGENT'] },
    { label: 'Taux de change', icon: 'pi-percentage', path: '/rates', roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'AUDITOR'] },
    { label: 'Grand livre', icon: 'pi-book', path: '/ledger', roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'AUDITOR'] },
    { label: 'Configuration', icon: 'pi-cog', path: '/config', roles: ['SUPER_ADMIN', 'AUDITOR'] }
  ];
  items = computed(() => this.nav.filter(i => this.auth.hasRole(...i.roles)));
}
