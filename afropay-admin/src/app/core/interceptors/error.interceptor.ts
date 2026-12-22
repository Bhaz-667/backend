import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { NotificationService } from '../services/notification.service';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService); const notif = inject(NotificationService);
  return next(req).pipe(catchError((e: HttpErrorResponse) => {
    if (e.status === 401 && !req.url.includes('/auth/login')) { notif.warn('Session expirée. Reconnectez-vous.'); auth.logout(); }
    else if (e.status === 403) notif.error('Action non autorisée pour votre rôle.');
    else if (e.status === 0) notif.error('API injoignable. Vérifiez que le back-end tourne sur le port 8080.');
    else if (e.status >= 500) notif.error('Erreur serveur. Réessayez plus tard.');
    return throwError(() => e);
  }));
};
