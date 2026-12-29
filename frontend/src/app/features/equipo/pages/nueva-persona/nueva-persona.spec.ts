import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { NuevaPersona } from './nueva-persona';

describe('NuevaPersona', () => {
  it('envía los datos y, si el email ya existe, lo dice en su campo', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(NuevaPersona);
    fixture.detectChanges();
    const pagina: HTMLElement = fixture.nativeElement;

    const escribir = (campo: string, valor: string) => {
      const input = pagina.querySelector<HTMLInputElement>(`[formControlName=${campo}]`)!;
      input.value = valor;
      input.dispatchEvent(new Event('input'));
    };
    escribir('email', 'montaje@email.com');
    escribir('password', '12345678');
    pagina.querySelector('form')!.dispatchEvent(new Event('submit'));

    const peticion = TestBed.inject(HttpTestingController).expectOne('/api/auth/registro');
    expect(peticion.request.body).toEqual({ email: 'montaje@email.com', password: '12345678', rol: 'MONTADOR' });
    peticion.flush({ mensaje: 'Ya existe un usuario con ese email' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(pagina.querySelector('mat-error')?.textContent).toContain('Ya existe un usuario');
  });
});
