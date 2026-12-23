import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { NotificationService } from '../services/notification.service';

const isAuthFlowUrl = (url: string): boolean =>
  url.includes('/admin/auth/login') ||
  url.includes('/admin/auth/refresh') ||
  url.includes('/admin/auth/logout') ||
  url.includes('/admin/auth/totp/enroll');

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notif = inject(NotificationService);
  return next(req).pipe(catchError((e: HttpErrorResponse) => {
    const apiMessage = typeof e.error?.message === 'string' ? e.error.message : undefined;

    if (isAuthFlowUrl(req.url)) {
      // Les écrans de connexion / enrôlement affichent eux-mêmes l'erreur.
      return throwError(() => e);
    }
    if (e.status === 401) {
      notif.warn(apiMessage ?? 'Session expirée. Reconnectez-vous.');
    } else if (e.status === 403) {
      notif.error(apiMessage ?? 'Action non autorisée pour votre rôle.');
    } else if (e.status === 0) {
      notif.error('API injoignable. Vérifiez que le back-end tourne sur le port 8080.');
    } else if (e.status === 400 || e.status === 404 || e.status === 409) {
      notif.error(apiMessage ?? 'Opération refusée par le serveur.');
    } else if (e.status >= 500) {
      notif.error(apiMessage ?? 'Erreur serveur. Réessayez plus tard.');
    }
    return throwError(() => e);
  }));
};
