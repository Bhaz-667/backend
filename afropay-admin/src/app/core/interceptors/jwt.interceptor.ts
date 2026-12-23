import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

const isCredentialEndpoint = (url: string): boolean =>
  url.includes('/admin/auth/login') ||
  url.includes('/admin/auth/refresh') ||
  url.includes('/admin/auth/logout') ||
  url.includes('/admin/auth/totp/enroll');

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();

  // Ne jamais écraser un en-tête Authorization explicite (ex: jeton d'enrôlement TOTP).
  const authReq = token && !req.headers.has('Authorization')
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status !== 401 || isCredentialEndpoint(req.url)) {
        return throwError(() => err);
      }
      // Un seul refresh est déclenché par AuthService ; les requêtes concurrentes attendent le même résultat.
      return auth.refreshAccessToken().pipe(
        switchMap(newToken => next(req.clone({ setHeaders: { Authorization: `Bearer ${newToken}` } }))),
        catchError(refreshErr => {
          auth.logout();
          return throwError(() => refreshErr);
        })
      );
    })
  );
};
