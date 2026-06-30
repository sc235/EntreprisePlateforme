import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { catchError, switchMap, throwError } from 'rxjs';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const token = authService.getAccessToken();

  let clonedReq = req;
  if (token) {
    clonedReq = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` }
    });
  }

  return next(clonedReq).pipe(
    catchError((error) => {
      // If unauthorized and not auth endpoints, attempt token refresh
      if (
        error instanceof HttpErrorResponse && 
        error.status === 401 && 
        !req.url.includes('/api/v1/auth/login') && 
        !req.url.includes('/api/v1/auth/refresh')
      ) {
        return authService.refreshToken().pipe(
          switchMap((response) => {
            const newRequest = req.clone({
              setHeaders: { Authorization: `Bearer ${response.accessToken}` }
            });
            return next(newRequest);
          }),
          catchError((refreshErr) => {
            // If refreshing fails, force logout
            authService.logout();
            return throwError(() => refreshErr);
          })
        );
      }
      return throwError(() => error);
    })
  );
};
