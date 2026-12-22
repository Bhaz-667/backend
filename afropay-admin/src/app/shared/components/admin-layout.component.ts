import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SidebarComponent } from './sidebar.component';
import { TopbarComponent } from './topbar.component';

@Component({
  selector: 'app-admin-layout', standalone: true, imports: [RouterOutlet, SidebarComponent, TopbarComponent],
  template: `<div class="shell"><app-sidebar /><div class="main"><app-topbar /><main><router-outlet /></main></div></div>`,
  styles: [`.shell{display:grid;grid-template-columns:240px 1fr;min-height:100vh}.main{min-width:0}main{padding:24px}
  @media(max-width:800px){.shell{grid-template-columns:1fr}}`]
})
export class AdminLayoutComponent {}
