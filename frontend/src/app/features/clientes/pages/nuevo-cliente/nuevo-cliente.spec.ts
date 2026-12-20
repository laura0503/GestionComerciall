import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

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

    http.expectNone('/api/empresas');
  });

  it('guarda el cliente y vuelve a la lista', () => {
    const navegar = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    escribir('nombre', 'Casa Lola');
    escribir('sector', 'Hostelería');
    escribir('provincia', 'Málaga');
    guardar();

    const peticion = http.expectOne('/api/empresas');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.body).toEqual({
      nombre: 'Casa Lola', sector: 'Hostelería', provincia: 'Málaga', estado: 'Potencial',
    });
    peticion.flush({ id: 1 });

    expect(navegar).toHaveBeenCalledWith(['/clientes']);
  });

  it('muestra en su campo el error que manda el backend', async () => {
    escribir('nombre', '   ');
    escribir('sector', 'Hostelería');
    escribir('provincia', 'Málaga');
    guardar();

    http.expectOne('/api/empresas').flush(
      { errores: { nombre: 'El nombre de la empresa es obligatorio' } },
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('El nombre de la empresa es obligatorio');
  });
});