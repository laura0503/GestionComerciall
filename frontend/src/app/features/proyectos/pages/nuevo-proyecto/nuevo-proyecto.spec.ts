import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { NuevoProyecto } from './nuevo-proyecto';

describe('NuevoProyecto', () => {
  let fixture: ComponentFixture<NuevoProyecto>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(NuevoProyecto);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();

    // al abrirse pide los clientes para el desplegable
    http.expectOne((peticion) => peticion.url === '/api/clientes').flush({
      contenido: [{ id: 1, nombre: 'Marta' }],
    });
  });

  // rellena el formulario (el desplegable de cliente, directamente en el formulario)
  function rellenar(fechaEntrega: string) {
    fixture.componentInstance['formulario'].setValue({
      titulo: 'Salón de Marta',
      presupuesto: 6000,
      fechaEntrega,
      clienteId: 1,
    });
  }

  function guardar() {
    fixture.nativeElement.querySelector('button[type="submit"]').click();
  }

  it('con una fecha de entrega pasada no llama al backend y lo dice en la fecha', async () => {
    rellenar('2018-11-02');
    guardar();
    await fixture.whenStable();

    http.expectNone('/api/proyectos');
    expect(fixture.nativeElement.textContent).toContain(
      'La fecha de entrega no puede ser anterior a hoy',
    );
  });

  it('si el backend rechaza la fecha, el error sale en la fecha', async () => {
    rellenar('');
    guardar();

    http.expectOne('/api/proyectos').flush(
      { errores: { fechaEntrega: 'La fecha de entrega no puede ser anterior a hoy' } },
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();

    const campoFecha = fixture.componentInstance['formulario'].controls.fechaEntrega;
    expect(campoFecha.getError('servidor')).toBe('La fecha de entrega no puede ser anterior a hoy');
    expect(fixture.nativeElement.textContent).toContain(
      'La fecha de entrega no puede ser anterior a hoy',
    );
    expect(fixture.nativeElement.textContent).not.toContain('No se ha podido guardar');
  });
});
