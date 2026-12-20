import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';

import { AuthService } from './auth.service';

// no necesitan token
const PUBLICAS = ['/api/auth/login', '/api/auth/refresh', '/api/auth/logout'];

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.token();

  if (!token || PUBLICAS.includes(req.url)) {
    return next(req);
  }

  return next(conToken(req, token)).pipe(
    catchError((error: HttpErrorResponse) => {
      // solo el 401 se arregla renovando
      if (error.status !== 401) return throwError(() => error);

      return auth.renovar().pipe(
        catchError((fallo: HttpErrorResponse) => {
          // sesión caducada o usuario desactivado: al login
          if (fallo.status === 401 || fallo.status === 403) {
            auth.logout();
            router.navigate(['/login']);
          }
          return throwError(() => fallo);
        }),
        // repite la petición original con el token nuevo
        switchMap(sesion => next(conToken(req, sesion.token)))
      );
    })
  );
};

// la petición no se puede modificar: se clona con la cabecera
function conToken(req: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
}