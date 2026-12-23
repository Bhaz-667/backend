import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { permissionGuard } from './core/guards/permission.guard';
import { AdminLayoutComponent } from './shared/components/admin-layout.component';
import { environment } from '../environments/environment';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent) },
  {
    path: '', component: AdminLayoutComponent, canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard', canActivate: [permissionGuard], data: { permission: 'dashboard.read' },
        loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent)
      },
      {
        path: 'transactions', canActivate: [permissionGuard], data: { permission: 'transactions.read' },
        loadComponent: () => import('./features/transactions/transactions.component').then(m => m.TransactionsComponent)
      },
      {
        path: 'transactions/:reference', canActivate: [permissionGuard], data: { permission: 'transactions.read' },
        loadComponent: () => import('./features/transactions/transaction-detail.component').then(m => m.TransactionDetailComponent)
      },
      {
        path: 'config', canActivate: [permissionGuard], data: { permission: 'config.read' },
        loadComponent: () => import('./features/config/config.component').then(m => m.ConfigComponent)
      },
      {
        path: 'users', canActivate: [permissionGuard], data: { permission: 'users.manage' },
        loadComponent: () => import('./features/users/users.component').then(m => m.UsersComponent)
      },
      {
        path: 'simulator', canActivate: [() => environment.demoMockEnabled, permissionGuard], data: { permission: 'simulator.use' },
        loadComponent: () => import('./features/simulator/mobile-money-simulator.component').then(m => m.MobileMoneySimulatorComponent)
      }
      // Écrans masqués faute d'endpoint back-end (fichiers conservés, non routés) :
      // refunds, support, rates, ledger.
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
