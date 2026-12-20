import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

// con sesión deja pasar; sin sesión, al login
export const authGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService).logueado() || router.createUrlTree(['/login']);
};