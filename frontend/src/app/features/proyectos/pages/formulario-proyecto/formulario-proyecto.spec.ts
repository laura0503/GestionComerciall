import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';

import { FormularioProyecto } from './formulario-proyecto';

describe('FormularioProyecto: nuevo', () => {
  let fixture: ComponentFixture<FormularioProyecto>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(FormularioProyecto);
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
      contactoId: null,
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

describe('FormularioProyecto: editar', () => {
  let fixture: ComponentFixture<FormularioProyecto>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        // finge que estamos en /proyectos/7/editar
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: '7' }) } } },
      ],
    });
    fixture = TestBed.createComponent(FormularioProyecto);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();

    http.expectOne((peticion) => peticion.url === '/api/clientes').flush({ contenido: [{ id: 19, nombre: 'Marta' }] });
    // un proyecto ya empezado, con una fecha que ya pasó y con contacto
    http.expectOne('/api/proyectos/7').flush({
      id: 7, titulo: 'Salón de Marta', presupuesto: 6000, fase: 'OBRA', fechaEntrega: '2025-03-01',
      clienteId: 19, clienteNombre: 'Marta', contactoId: 4, contactoNombre: 'Luis', espacio: null,
    });
    http.expectOne('/api/clientes/19/contactos').flush([{ id: 4, nombre: 'Luis', apellidos: null }]);
    fixture.detectChanges();
  });

  it('rellena el formulario con los datos del proyecto', () => {
    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Editar proyecto');
    expect(fixture.componentInstance['formulario'].getRawValue()).toEqual({
      titulo: 'Salón de Marta', presupuesto: 6000, fechaEntrega: '2025-03-01', clienteId: 19, contactoId: 4,
    });
  });

  it('corrige el presupuesto con un PUT (aunque la fecha ya pasó) y vuelve a la ficha', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture.componentInstance['formulario'].controls.presupuesto.setValue(6500);
    fixture.nativeElement.querySelector('button[type="submit"]').click();

    const peticion = http.expectOne('/api/proyectos/7');
    expect(peticion.request.method).toBe('PUT');
    expect(peticion.request.body).toEqual({
      titulo: 'Salón de Marta', presupuesto: 6500, fechaEntrega: '2025-03-01', clienteId: 19, contactoId: 4,
    });
    peticion.flush({});

    expect(navegar).toHaveBeenCalledWith(['/proyectos', 7]);
  });

  it('al cambiar de cliente se quita el contacto, que era del otro', () => {
    fixture.componentInstance['formulario'].controls.clienteId.setValue(20);

    expect(fixture.componentInstance['formulario'].controls.contactoId.value).toBeNull();
    http.expectOne('/api/clientes/20/contactos').flush([]);
  });
});
