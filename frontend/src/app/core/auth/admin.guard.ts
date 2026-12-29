import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

// solo Dirección; los demás vuelven a proyectos. Es por comodidad: quien protege es el backend (403)
export const adminGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService).rol() === 'ADMIN' || router.createUrlTree(['/proyectos']);
};
