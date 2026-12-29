import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';

import { NuevoCliente } from './nuevo-cliente';

describe('NuevoCliente', () => {
  let fixture: ComponentFixture<NuevoCliente>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(NuevoCliente);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  // escribe en un campo como lo haría una persona
  function escribir(campo: string, valor: string) {
    const input = fixture.nativeElement.querySelector(`[formControlName="${campo}"]`);
    input.value = valor;
    input.dispatchEvent(new Event('input'));
  }

  function guardar() {
    fixture.nativeElement.querySelector('button[type="submit"]').click();
  }

  it('si faltan datos, no llama al backend', () => {
    guardar();

    http.expectNone('/api/clientes');
  });

  it('guarda el cliente y vuelve a la lista', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    escribir('nombre', 'Casa Lola');
    escribir('telefono', '600111222');
    escribir('provincia', 'Málaga');
    guardar();

    const peticion = http.expectOne('/api/clientes');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.body).toEqual({
      nombre: 'Casa Lola', telefono: '600111222', email: '', provincia: 'Málaga',
    });
    peticion.flush({ id: 1 });

    expect(navegar).toHaveBeenCalledWith(['/clientes']);
  });

  it('si se viene de crear una cita, vuelve a ella con el cliente elegido', () => {
    TestBed.inject(ActivatedRoute).snapshot.queryParams = { paraCita: 'true', fecha: '2027-01-05', hora: '10:00' };
    fixture = TestBed.createComponent(NuevoCliente);
    fixture.detectChanges();
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    escribir('nombre', 'Casa Lola');
    escribir('provincia', 'Málaga');
    guardar();
    http.expectOne('/api/clientes').flush({ id: 7 });

    expect(navegar).toHaveBeenCalledWith(['/citas/nueva'], {
      queryParams: { fecha: '2027-01-05', hora: '10:00', cliente: 7 },
    });
  });

  it('muestra en su campo el error que manda el backend', async () => {
    escribir('nombre', '   ');
    escribir('provincia', 'Málaga');
    guardar();

    http.expectOne('/api/clientes').flush(
      { errores: { nombre: 'El nombre del cliente es obligatorio' } },
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('El nombre del cliente es obligatorio');
  });

  it('con un email mal escrito no llama al backend', () => {
    escribir('nombre', 'Casa Lola');
    escribir('email', 'lola-sin-arroba');
    escribir('provincia', 'Málaga');
    guardar();

    http.expectNone('/api/clientes');
  });
});