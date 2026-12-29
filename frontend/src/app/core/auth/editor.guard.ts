import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

// formularios de crear y editar: Montaje no entra, vuelve a proyectos
export const editorGuard: CanActivateFn = () => {
  const router = inject(Router);
  return inject(AuthService).puedeEditar() || router.createUrlTree(['/proyectos']);
};
