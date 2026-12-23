import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { Permission } from '../rbac';

/** Vérifie une permission déclarée dans `data: { permission: '...' }`. */
export const permissionGuard: CanActivateFn = route => {
  const auth = inject(AuthService);
  const permission = route.data['permission'] as Permission | undefined;
  if (!permission || auth.can(permission)) return true;
  return inject(Router).createUrlTree(['/dashboard']);
};
