import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';

import { Habitacion } from '../../../../shared/habitacion/habitacion';
import { Proyecto } from '../../models/proyecto';
import { TarjetaProyecto } from './tarjeta-proyecto';

const PISO: Proyecto = {
  id: 7, titulo: 'Piso de Ana', presupuesto: 6000, fase: 'DISENO', fechaEntrega: null,
  clienteId: 19, clienteNombre: 'Ana', contactoId: null, contactoNombre: null, espacio: null,
};

describe('TarjetaProyecto', () => {
  let fixture: ComponentFixture<TarjetaProyecto>;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    fixture = TestBed.createComponent(TarjetaProyecto);
  });

  // el dibujo que pinta el pósit (el componente app-habitacion de dentro)
  function dibujo(proyecto: Proyecto): Habitacion {
    fixture.componentRef.setInput('proyecto', proyecto);
    fixture.detectChanges();
    return fixture.debugElement.query(By.directive(Habitacion)).componentInstance;
  }

  it('dibuja su primer espacio con sus colores', () => {
    const habitacion = dibujo({
      ...PISO,
      espacio: { tipo: 'BANO', pared: '#dce9f2', suelo: '#a87b55', muebles: '#3f5468', detalles: '#e9c27a' },
    });

    expect(habitacion.tipo()).toBe('BANO');
    expect(habitacion.pared()).toBe('#dce9f2');
  });

  it('sin espacios, dibuja un salón con los colores de ejemplo', () => {
    const habitacion = dibujo(PISO);

    expect(habitacion.tipo()).toBe('SALON');
    expect(habitacion.pared()).toMatch(/^#[0-9a-f]{6}$/);
  });
});
