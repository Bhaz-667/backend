import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SidebarComponent } from './sidebar.component';
import { TopbarComponent } from './topbar.component';
import { RoleBannerComponent } from './role-banner.component';

@Component({
  selector: 'app-admin-layout', standalone: true,
  imports: [RouterOutlet, SidebarComponent, TopbarComponent, RoleBannerComponent],
  template: `
  <div class="app-shell">
    <app-sidebar />
    <div class="app-main">
      <app-topbar />
      <app-role-banner />
      <main class="app-content"><router-outlet /></main>
    </div>
  </div>`,
  styles: [`
  .app-shell { min-height: 100vh; }
  .app-main { margin-left: var(--sidebar-w); min-width: 0; display: flex; flex-direction: column; min-height: 100vh; }
  .app-content {
    width: 100%;
    max-width: var(--content-max);
    margin: 0 auto;
    padding: 24px 28px 48px;
    flex: 1;
  }
  @media (max-width: 900px) {
    .app-main { margin-left: 0; }
    .app-content { padding: 18px 16px 36px; }
  }`]
})
export class AdminLayoutComponent {}
