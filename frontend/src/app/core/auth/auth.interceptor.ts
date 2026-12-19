import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';

import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).token();

  // sin sesión, o en login/logout, la petición sale tal cual
  if (!token || req.url.startsWith('/api/auth/')) {
    return next(req);
  }

  // la petición no se puede modificar: se clona con la cabecera
  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};