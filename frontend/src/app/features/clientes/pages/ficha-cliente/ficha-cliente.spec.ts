import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { FichaCliente } from './ficha-cliente';

describe('FichaCliente', () => {
  let harness: RouterTestingHarness;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'clientes/:id', component: FichaCliente }]),
      ],
    });
    harness = await RouterTestingHarness.create();
    http = TestBed.inject(HttpTestingController);
  });

  it('pide el cliente de la URL y lo muestra', async () => {
    await harness.navigateByUrl('/clientes/7');

    http.expectOne('/api/clientes/7').flush({
      id: 7, nombre: 'Casa Lola', telefono: '600111222', email: 'lola@email.com', provincia: 'Málaga',
    });
    harness.detectChanges();

    const texto = harness.routeNativeElement?.textContent;
    expect(texto).toContain('Casa Lola');
    expect(texto).toContain('600111222 · lola@email.com');
  });

  it('avisa si el cliente no existe', async () => {
    await harness.navigateByUrl('/clientes/99');

    http.expectOne('/api/clientes/99').flush(null, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('Este cliente no existe');
  });

  it('muestra los proyectos del cliente como pósits', async () => {
    await harness.navigateByUrl('/clientes/7');
    http.expectOne('/api/clientes/7').flush({ id: 7, nombre: 'Casa Lola', provincia: 'Málaga' });

    http.expectOne('/api/clientes/7/proyectos').flush([
      {
        id: 3, titulo: 'Cocina de Lola', presupuesto: 9000, fase: 'OBRA', fechaEntrega: null,
        clienteId: 7, clienteNombre: 'Casa Lola', contactoId: null, contactoNombre: null,
      },
    ]);
    harness.detectChanges();

    const posit: HTMLAnchorElement = harness.routeNativeElement!.querySelector('app-tarjeta-proyecto a')!;
    expect(posit.textContent).toContain('Cocina de Lola');
    expect(posit.getAttribute('href')).toBe('/proyectos/3');
  });

  it('avisa si el cliente aún no tiene proyectos', async () => {
    await harness.navigateByUrl('/clientes/7');
    http.expectOne('/api/clientes/7').flush({ id: 7, nombre: 'Casa Lola', provincia: 'Málaga' });

    http.expectOne('/api/clientes/7/proyectos').flush([]);
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('Este cliente aún no tiene proyectos.');
  });
});
