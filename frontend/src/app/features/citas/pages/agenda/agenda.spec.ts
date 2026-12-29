import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Agenda } from './agenda';

// una cita del martes 5 de enero de 2027
const cita = (id: number, hora: string) => ({
  id, tipo: 'VISITA', asunto: 'Medir el salón', descripcion: null,
  fecha: `2027-01-05T${hora}:00`, completada: false, clienteId: 19,
});

describe('Agenda', () => {
  let fixture: ComponentFixture<Agenda>;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.setItem('sesion', JSON.stringify({ rol: 'DISENADOR', email: 'laura@email.com' }));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(Agenda);
    fixture.componentInstance['dia'].set(new Date(2027, 0, 5));
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/clientes?size=100').flush({ contenido: [{ id: 19, nombre: 'Marta' }] });
  });

  afterEach(() => localStorage.removeItem('sesion'));

  function pantalla(): HTMLElement {
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  function pulsar(texto: string): void {
    [...pantalla().querySelectorAll('button')].find((b) => b.textContent!.trim() === texto)!.click();
    fixture.detectChanges();
  }

  it('pide la semana de lunes a domingo y pone la cita en su hora, con el nombre del cliente', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush([cita(1, '10:30')]);

    const fila = [...pantalla().querySelectorAll('tbody tr')].find((f) => f.textContent!.includes('10:00'))!;
    expect(fila.querySelectorAll('td')[1].textContent).toContain('Marta'); // la columna del martes
    expect(fila.textContent).toContain('10:30 Visita');
    expect(fila.querySelector('.cita')!.getAttribute('href')).toBe('/citas/1/editar');
  });

  it('pinchar un hueco lleva al formulario con su día y su hora', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush([]);
    const primero = pantalla().querySelector('.hueco')!; // lunes a las 9
    expect(primero.getAttribute('href')).toBe('/citas/nueva?fecha=2027-01-04&hora=09:00');
  });

  it('una cita fuera del horario normal también se ve', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush([cita(1, '21:00')]);
    expect(pantalla().querySelector('.cita')?.textContent).toContain('21:00');
  });

  it('dice quién va, y "Mis citas" deja solo las de quien ha entrado', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush([
      { ...cita(1, '10:00'), responsable: 'laura@email.com' },
      { ...cita(2, '11:00'), responsable: 'ana@email.com' },
      { ...cita(3, '12:00'), responsable: null },
    ]);
    const quien = () => [...pantalla().querySelectorAll('.quien')].map((q) => q.textContent!.trim());
    expect(quien()).toEqual(['Va laura', 'Va ana', 'Sin asignar']);

    pulsar('Mis citas');
    expect(quien()).toEqual(['Va laura']);
  });

  it('con la flecha pide la semana siguiente', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush([]);
    pulsar('›');
    http.expectOne('/api/citas?desde=2027-01-11&hasta=2027-01-17');
  });

  it('en el mes salen 3 citas por día y "+1 más"; al pinchar el día se abre su semana', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush([]);
    pulsar('Mes');
    http
      .expectOne('/api/citas?desde=2026-12-28&hasta=2027-01-31')
      .flush([cita(1, '09:00'), cita(2, '10:00'), cita(3, '11:00'), cita(4, '12:00')]);

    const martes = pantalla().querySelectorAll<HTMLButtonElement>('.dia')[8];
    expect(martes.querySelectorAll('.mini').length).toBe(3);
    expect(martes.textContent).toContain('+1 más');

    martes.click();
    fixture.detectChanges();
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10');
    expect(pantalla().querySelector('.semana')).not.toBeNull();
  });

  it('si no se pueden cargar, lo dice', () => {
    http.expectOne('/api/citas?desde=2027-01-04&hasta=2027-01-10').flush(null, { status: 500, statusText: 'Error' });
    expect(pantalla().textContent).toContain('No se han podido cargar las citas');
  });
});
