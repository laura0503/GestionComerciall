import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ListaClientes } from './lista-clientes';

// respuesta falsa del backend con un solo cliente
function paginaCon(nombre: string) {
  return {
    contenido: [{ id: 1, nombre, sector: 'Hostelería', provincia: 'Málaga', estado: 'ACTIVA' }],
    pagina: 0, tamano: 20, totalElementos: 1, totalPaginas: 1,
  };
}

describe('ListaClientes', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
  });

  it('al abrir, muestra los clientes que devuelve la API', async () => {
    const fixture = TestBed.createComponent(ListaClientes);
    fixture.detectChanges(); // lanza ngOnInit

    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/empresas/buscar?nombre=').flush(paginaCon('Casa Lola'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Casa Lola');
  });

  it('al escribir deprisa, hace una sola búsqueda', async () => {
    const fixture = TestBed.createComponent(ListaClientes);
    fixture.detectChanges();

    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/empresas/buscar?nombre=').flush(paginaCon('Casa Lola'));

    const caja: HTMLInputElement = fixture.nativeElement.querySelector('input');
    for (const texto of ['b', 'ba', 'bar']) {
      caja.value = texto;
      caja.dispatchEvent(new Event('input'));
    }
    await new Promise((seguir) => setTimeout(seguir, 400)); // más que los 300 de espera

    http.expectOne('/api/empresas/buscar?nombre=bar').flush(paginaCon('Bar Pepe'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Bar Pepe');
    http.verify(); // no queda ninguna petición de más
  });
});