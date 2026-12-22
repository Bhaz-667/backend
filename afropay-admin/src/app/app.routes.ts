import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';
import { AdminLayoutComponent } from './shared/components/admin-layout.component';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent) },
  {
    path: '', component: AdminLayoutComponent, canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'transactions', loadComponent: () => import('./features/transactions/transactions.component').then(m => m.TransactionsComponent) },
      { path: 'refunds', canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'OPS_AGENT', 'AUDITOR'] }, loadComponent: () => import('./features/refunds/refunds.component').then(m => m.RefundsComponent) },
      { path: 'support', canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN', 'OPS_AGENT', 'SUPPORT_AGENT'] }, loadComponent: () => import('./features/support/support.component').then(m => m.SupportComponent) },
      { path: 'rates', canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'AUDITOR'] }, loadComponent: () => import('./features/rates/rates.component').then(m => m.RatesComponent) },
      { path: 'ledger', canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN', 'FINANCE_ADMIN', 'AUDITOR'] }, loadComponent: () => import('./features/ledger/ledger.component').then(m => m.LedgerComponent) },
      { path: 'config', canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN', 'AUDITOR'] }, loadComponent: () => import('./features/config/config.component').then(m => m.ConfigComponent) }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
