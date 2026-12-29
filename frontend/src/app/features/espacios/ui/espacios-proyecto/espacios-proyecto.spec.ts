import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Espacio } from '../../models/espacio';
import { EspaciosProyecto } from './espacios-proyecto';

const SALON: Espacio = {
  id: 1, proyectoId: 7, tipo: 'SALON', nombre: null,
  pared: '#c9cdb4', suelo: '#b98d62', muebles: '#5f6b45', detalles: '#d99a6c',
};
const NINOS: Espacio = {
  id: 2, proyectoId: 7, tipo: 'DORMITORIO', nombre: 'Dormitorio de los niños',
  pared: '#dce9f2', suelo: '#a87b55', muebles: '#3f5468', detalles: '#e9c27a',
};

describe('EspaciosProyecto', () => {
  let fixture: ComponentFixture<EspaciosProyecto>;
  let http: HttpTestingController;

  beforeEach(() => abrirComo('DISENADOR'));
  afterEach(() => localStorage.removeItem('sesion'));

  function abrirComo(rol: string): void {
    localStorage.setItem('sesion', JSON.stringify({ rol }));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(EspaciosProyecto);
    fixture.componentRef.setInput('proyectoId', 7); // como <app-espacios-proyecto [proyectoId]="7" />
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  }

  function pantalla(): HTMLElement {
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  function pestanas(): string[] {
    return [...pantalla().querySelectorAll('.pestana')].map((b) => b.textContent!.trim());
  }

  it('sin espacios, lo dice y ofrece añadir el primero', () => {
    http.expectOne('/api/proyectos/7/espacios').flush([]);

    expect(pantalla().textContent).toContain('Este proyecto aún no tiene espacios');
    expect(pestanas()).toEqual(['+ Añadir espacio']);
  });

  it('Montaje ve los espacios, pero no puede añadir ni cambiar colores', () => {
    TestBed.resetTestingModule();
    abrirComo('MONTADOR');
    http.expectOne('/api/proyectos/7/espacios').flush([SALON]);

    expect(pestanas()).toEqual(['Salón']);
    expect(pantalla().querySelector<HTMLInputElement>('input[type="color"]')!.disabled).toBe(true);
  });

  it('una pestaña por espacio (el nombre si lo tiene) y el primero elegido', () => {
    http.expectOne('/api/proyectos/7/espacios').flush([SALON, NINOS]);

    expect(pestanas()).toEqual(['Salón', 'Dormitorio de los niños', '+ Añadir espacio']);
    expect(pantalla().querySelector('.elegida')!.textContent).toContain('Salón');
  });

  it('al pinchar otra pestaña se ven sus colores', () => {
    http.expectOne('/api/proyectos/7/espacios').flush([SALON, NINOS]);

    (pantalla().querySelectorAll('.pestana')[1] as HTMLButtonElement).click();

    const pared = pantalla().querySelector<HTMLInputElement>('input[type="color"]')!;
    expect(pared.value).toBe('#dce9f2');
  });

  it('añade un espacio con su tipo y su nombre y lo deja elegido', () => {
    http.expectOne('/api/proyectos/7/espacios').flush([SALON]);
    (pantalla().querySelector('.nueva') as HTMLButtonElement).click();

    fixture.componentInstance['formulario'].setValue({ tipo: 'DORMITORIO', nombre: 'Dormitorio de los niños' });
    (pantalla().querySelector('form button[type="submit"]') as HTMLButtonElement).click();

    const peticion = http.expectOne('/api/proyectos/7/espacios');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.body).toEqual({ tipo: 'DORMITORIO', nombre: 'Dormitorio de los niños' });
    peticion.flush(NINOS);

    expect(pestanas()).toEqual(['Salón', 'Dormitorio de los niños', '+ Añadir espacio']);
    expect(pantalla().querySelector('.elegida')!.textContent).toContain('Dormitorio de los niños');
  });

  it('al elegir un color guarda el espacio con los 4 colores, cambiando solo ese', () => {
    http.expectOne('/api/proyectos/7/espacios').flush([SALON]);

    const suelo = pantalla().querySelectorAll<HTMLInputElement>('input[type="color"]')[1];
    suelo.value = '#3a2a20';
    suelo.dispatchEvent(new Event('change'));

    const peticion = http.expectOne('/api/proyectos/7/espacios/1');
    expect(peticion.request.method).toBe('PUT');
    expect(peticion.request.body).toEqual({
      tipo: 'SALON', nombre: null,
      pared: '#c9cdb4', suelo: '#3a2a20', muebles: '#5f6b45', detalles: '#d99a6c',
    });
  });
});
