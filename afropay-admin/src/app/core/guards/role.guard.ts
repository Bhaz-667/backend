import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../models';
import { AuthService } from '../services/auth.service';

/** Les rôles autorisés sont déclarés dans `data: { roles: [...] }` de la route. */
export const roleGuard: CanActivateFn = route => {
  const roles = (route.data['roles'] ?? []) as Role[];
  return inject(AuthService).hasRole(...roles) ? true : inject(Router).createUrlTree(['/dashboard']);
};
