import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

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
            providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
  });

  it('al abrir, muestra los clientes que devuelve la API', async () => {
    const fixture = TestBed.createComponent(ListaClientes);
    fixture.detectChanges(); // lanza ngOnInit

    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/empresas/buscar?nombre=&page=0&size=20').flush(paginaCon('Casa Lola'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Casa Lola');
  });

  it('al escribir deprisa, hace una sola búsqueda', async () => {
    const fixture = TestBed.createComponent(ListaClientes);
    fixture.detectChanges();

    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/empresas/buscar?nombre=&page=0&size=20').flush(paginaCon('Casa Lola'));

    const caja: HTMLInputElement = fixture.nativeElement.querySelector('input');
    for (const texto of ['b', 'ba', 'bar']) {
      caja.value = texto;
      caja.dispatchEvent(new Event('input'));
    }
    await new Promise((seguir) => setTimeout(seguir, 400)); // más que los 300 de espera

    http.expectOne('/api/empresas/buscar?nombre=bar&page=0&size=20').flush(paginaCon('Bar Pepe'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Bar Pepe');
    http.verify(); // no queda ninguna petición de más
  });

    it('pasa de página y vuelve a la primera al buscar', async () => {
    const fixture = TestBed.createComponent(ListaClientes);
    fixture.detectChanges();

    const http = TestBed.inject(HttpTestingController);
    http
      .expectOne('/api/empresas/buscar?nombre=&page=0&size=20')
      .flush({ ...paginaCon('Casa Lola'), totalPaginas: 2 });
    await fixture.whenStable();

    const [anterior, siguiente] = fixture.nativeElement.querySelectorAll('button');
    expect(anterior.disabled).toBe(true); // en la primera no hay anterior
    siguiente.click();

    http
      .expectOne('/api/empresas/buscar?nombre=&page=1&size=20')
      .flush({ ...paginaCon('Bar Pepe'), pagina: 1, totalPaginas: 2 });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Página 2 de 2');
    expect(siguiente.disabled).toBe(true); // en la última no hay siguiente

    const caja: HTMLInputElement = fixture.nativeElement.querySelector('input');
    caja.value = 'lola';
    caja.dispatchEvent(new Event('input'));
    await new Promise((seguir) => setTimeout(seguir, 400));

    http.expectOne('/api/empresas/buscar?nombre=lola&page=0&size=20');
    http.verify();
  });
});