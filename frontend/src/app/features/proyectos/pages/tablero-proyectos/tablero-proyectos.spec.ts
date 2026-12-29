import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { TableroProyectos } from './tablero-proyectos';

const SALON = {
  id: 7, titulo: 'Salón de Marta', presupuesto: 6000, fase: 'DISENO', fechaEntrega: null,
  clienteId: 19, clienteNombre: 'Marta', contactoId: null, contactoNombre: null, espacio: null,
};

describe('TableroProyectos', () => {
  afterEach(() => localStorage.removeItem('sesion'));

  function abrirComo(rol: string): HTMLElement {
    localStorage.setItem('sesion', JSON.stringify({ rol }));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(TableroProyectos);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController)
      .expectOne((peticion) => peticion.url === '/api/proyectos')
      .flush({ contenido: [SALON] });
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  it('Diseño puede crear proyectos y arrastrar los pósits', () => {
    const pantalla = abrirComo('DISENADOR');
    expect(pantalla.textContent).toContain('Nuevo proyecto');
    expect(pantalla.querySelector('.cdk-drag-disabled')).toBeNull();
  });

  it('Montaje ve los pósits, pero ni crea ni arrastra', () => {
    const pantalla = abrirComo('MONTADOR');
    expect(pantalla.textContent).toContain('Salón de Marta');
    expect(pantalla.textContent).not.toContain('Nuevo proyecto');
    expect(pantalla.querySelector('.cdk-drag-disabled')).not.toBeNull();
  });
});
