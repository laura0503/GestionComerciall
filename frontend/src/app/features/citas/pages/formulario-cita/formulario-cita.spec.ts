import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';

import { FormularioCita } from './formulario-cita';

describe('FormularioCita: nueva', () => {
  let fixture: ComponentFixture<FormularioCita>;
  let http: HttpTestingController;

  // se abre desde el hueco del martes 5 a las 10:00
  beforeEach(() => {
    const queryParamMap = convertToParamMap({ fecha: '2027-01-05', hora: '10:00' });
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap, paramMap: convertToParamMap({}) } } },
      ],
    });
    fixture = TestBed.createComponent(FormularioCita);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/clientes?size=100').flush({ contenido: [{ id: 19, nombre: 'Marta' }] });
    http.expectOne('/api/usuarios/equipo').flush([{ email: 'laura@email.com', rol: 'DISENADOR' }]);
  });

  function guardar(): void {
    fixture.nativeElement.querySelector('button[type="submit"]').click();
  }

  it('trae el día y la hora del hueco, guarda y vuelve a esa semana', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture.componentInstance['formulario'].patchValue({ clienteId: 19, asunto: 'Medir el salón' });
    guardar();

    const peticion = http.expectOne('/api/citas');
    expect(peticion.request.body).toEqual({
      clienteId: 19, tipo: 'VISITA', asunto: 'Medir el salón', fecha: '2027-01-05T10:00:00', descripcion: null, responsable: null,
    });
    peticion.flush({ id: 1 });
    expect(navegar).toHaveBeenCalledWith(['/citas'], { queryParams: { dia: '2027-01-05' } });
  });

  it('sin cliente ni asunto no llama al backend', () => {
    guardar();
    http.expectNone('/api/citas');
  });

  it('si el cliente no existe, lo dice en su campo', async () => {
    fixture.componentInstance['formulario'].patchValue({ clienteId: 19, asunto: 'Medir el salón' });
    guardar();
    http.expectOne('/api/citas').flush({ mensaje: 'El cliente 19 no existe' }, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('mat-error').textContent).toContain('El cliente 19 no existe');
  });
});

describe('FormularioCita: editar', () => {
  let fixture: ComponentFixture<FormularioCita>;
  let http: HttpTestingController;
  const CITA = {
    id: 7, tipo: 'LLAMADA', asunto: 'Confirmar fecha', descripcion: null,
    fecha: '2027-01-05T10:30:00', completada: false, clienteId: 19, responsable: 'ex@email.com',
  };

  // se abre /citas/7/editar
  beforeEach(async () => {
    const snapshot = { queryParamMap: convertToParamMap({}), paramMap: convertToParamMap({ id: '7' }) };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot } },
      ],
    });
    fixture = TestBed.createComponent(FormularioCita);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/clientes?size=100').flush({ contenido: [{ id: 19, nombre: 'Marta' }] });
    http.expectOne('/api/usuarios/equipo').flush([{ email: 'laura@email.com', rol: 'DISENADOR' }]);
    http.expectOne('/api/citas/7').flush(CITA);
    await fixture.whenStable();
  });

  const boton = (texto: string): HTMLButtonElement | undefined =>
    [...fixture.nativeElement.querySelectorAll('button')].find((b) => b.textContent.includes(texto));

  it('trae los datos de la cita y guarda los cambios con PUT', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    fixture.componentInstance['formulario'].patchValue({
      fecha: '2027-01-12', // una semana después
      responsable: 'laura@email.com', // y va otra persona
    });
    boton('Guardar')!.click();

    const peticion = http.expectOne('/api/citas/7');
    expect(peticion.request.method).toBe('PUT');
    expect(peticion.request.body).toEqual({
      clienteId: 19, tipo: 'LLAMADA', asunto: 'Confirmar fecha', fecha: '2027-01-12T10:30:00', descripcion: null,
      responsable: 'laura@email.com',
    });
    peticion.flush(CITA);
    expect(navegar).toHaveBeenCalledWith(['/citas'], { queryParams: { dia: '2027-01-12' } });
  });

  it('si quien iba ya no está en el equipo, sigue saliendo como opción', () => {
    expect(fixture.componentInstance['fueraDelEquipo']()).toBe('ex@email.com');
  });

  it('marcarla como hecha lo enseña y quita el botón, sin perder lo que se estaba escribiendo', async () => {
    fixture.componentInstance['formulario'].patchValue({ asunto: 'A medias' });
    boton('Marcar como hecha')!.click();
    http.expectOne('/api/citas/7/completar').flush({ ...CITA, completada: true });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('✓ Hecha');
    expect(boton('Marcar como hecha')).toBeUndefined();
    expect(fixture.componentInstance['formulario'].value.asunto).toBe('A medias');
  });
});
