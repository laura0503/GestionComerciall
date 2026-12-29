import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { ListaEquipo } from './lista-equipo';

const EQUIPO = [
  { id: 1, email: 'admin@email.com', rol: 'ADMIN', activo: true },
  { id: 2, email: 'laura@email.com', rol: 'DISENADOR', activo: true },
];

describe('ListaEquipo', () => {
  let fixture: ComponentFixture<ListaEquipo>;
  let http: HttpTestingController;

  // entra admin@email.com y se carga la lista
  beforeEach(async () => {
    localStorage.setItem('sesion', JSON.stringify({ token: 't', refreshToken: 'r', email: 'admin@email.com', rol: 'ADMIN' }));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(ListaEquipo);
    fixture.detectChanges();
    http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/usuarios?size=100').flush({ contenido: EQUIPO });
    await fixture.whenStable();
  });

  afterEach(() => localStorage.removeItem('sesion'));

  const filas = (): HTMLElement[] => [...fixture.nativeElement.querySelectorAll('li')];

  it('muestra a cada persona con su rol, y a ti no te deja cambiarte', () => {
    const [yo, laura] = filas();
    expect(yo.querySelector('select')!.disabled).toBe(true);
    expect(yo.querySelector('button')!.disabled).toBe(true);
    expect(laura.textContent).toContain('laura@email.com');
    expect(laura.querySelector('select')!.value).toBe('DISENADOR');
  });

  it('desactivar a alguien lo marca en su fila', async () => {
    filas()[1].querySelector('button')!.click();
    http.expectOne('/api/usuarios/2/desactivar').flush({ ...EQUIPO[1], activo: false });
    await fixture.whenStable();

    expect(filas()[1].textContent).toContain('No puede entrar');
    expect(filas()[1].querySelector('button')!.textContent).toContain('Activar');
  });

  it('si falla el cambio de rol, vuelve al que tenía y lo dice en su fila', async () => {
    const rol = filas()[1].querySelector('select')!;
    rol.value = 'MONTADOR';
    rol.dispatchEvent(new Event('change'));

    const peticion = http.expectOne('/api/usuarios/2/rol');
    expect(peticion.request.body).toEqual({ rol: 'MONTADOR' });
    peticion.flush({ mensaje: 'No se puede' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(rol.value).toBe('DISENADOR');
    expect(filas()[1].textContent).toContain('No se puede');
  });
});
