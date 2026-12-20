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

    http.expectOne('/api/empresas/7').flush({
      id: 7, nombre: 'Casa Lola', sector: 'Hostelería', provincia: 'Málaga', estado: 'Cliente',
    });
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('Casa Lola');
  });

  it('avisa si el cliente no existe', async () => {
    await harness.navigateByUrl('/clientes/99');

    http.expectOne('/api/empresas/99').flush(null, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('Este cliente no existe');
  });
});