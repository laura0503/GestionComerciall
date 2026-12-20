import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ListaClientes } from './lista-clientes';

describe('ListaClientes', () => {
  it('muestra los clientes que devuelve la API', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(ListaClientes);
    fixture.detectChanges(); // lanza ngOnInit

    // respuesta falsa del backend
    TestBed.inject(HttpTestingController).expectOne('/api/empresas').flush({
      contenido: [{ id: 1, nombre: 'Casa Lola', sector: 'Hostelería', provincia: 'Málaga', estado: 'ACTIVA' }],
      pagina: 0, tamano: 20, totalElementos: 1, totalPaginas: 1,
    });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Casa Lola');
  });
});