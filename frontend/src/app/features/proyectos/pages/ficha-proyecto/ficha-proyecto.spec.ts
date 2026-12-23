import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';

import { Proyecto } from '../../models/proyecto';
import { FichaProyecto } from './ficha-proyecto';

const SALON: Proyecto = {
  id: 7,
  titulo: 'Salón de Marta',
  presupuesto: 6000,
  fase: 'DISENO',
  fechaEntrega: '2027-02-12',
  clienteId: 19,
  clienteNombre: 'Marta',
  contactoId: null,
  contactoNombre: null,
  espacio: null,
};

describe('FichaProyecto', () => {
  let fixture: ComponentFixture<FichaProyecto>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        // finge que estamos en /proyectos/7
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: '7' }) } } },
      ],
    });
    fixture = TestBed.createComponent(FichaProyecto);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  function texto(): string {
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('muestra el proyecto con su fase, su entrega y su presupuesto', () => {
    http.expectOne('/api/proyectos/7').flush(SALON);
    http.expectOne('/api/clientes/19').flush({ id: 19, nombre: 'Marta', telefono: '600111222' });

    expect(texto()).toContain('Salón de Marta');
    expect(texto()).toContain('Diseño, entrega el 12/02/2027');
    expect(texto()).toMatch(/6.000/); // 6.000 € en la app, €6,000 en los tests (en inglés)
    expect(texto()).toContain('600111222');
    expect(texto()).toContain('Sin contacto');
  });

  it('el nombre del cliente lleva a su ficha', () => {
    http.expectOne('/api/proyectos/7').flush(SALON);
    http.expectOne('/api/clientes/19').flush({ id: 19, nombre: 'Marta' });
    fixture.detectChanges();

    const enlace: HTMLAnchorElement = fixture.nativeElement.querySelector('.datos a');
    expect(enlace.textContent).toContain('Marta');
    expect(enlace.getAttribute('href')).toBe('/clientes/19');
  });

  it('si el proyecto no existe, lo dice', () => {
    http.expectOne('/api/proyectos/7').flush(null, { status: 404, statusText: 'Not Found' });

    expect(texto()).toContain('Este proyecto no existe');
  });
});
