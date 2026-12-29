import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, provideRouter } from '@angular/router';

import { adminGuard } from './admin.guard';
import { AuthService } from './auth.service';

describe('adminGuard', () => {
  function entrarComo(rol: string) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { rol: () => rol } }],
    });
    return TestBed.runInInjectionContext(() =>
      adminGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );
  }

  it('Dirección entra', () => expect(entrarComo('ADMIN')).toBe(true));

  it('los demás van a proyectos', () => expect(String(entrarComo('DISENADOR'))).toBe('/proyectos'));
});
