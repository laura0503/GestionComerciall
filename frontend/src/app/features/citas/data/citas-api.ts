import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Cita, DatosCita } from '../models/cita';

@Injectable({ providedIn: 'root' })
export class CitasApi {
  private readonly http = inject(HttpClient);

  // los dos días incluidos, en formato "2027-01-04"
  entre(desde: string, hasta: string): Observable<Cita[]> {
    return this.http.get<Cita[]>('/api/citas', { params: { desde, hasta } });
  }

  buscarPorId(id: number): Observable<Cita> {
    return this.http.get<Cita>(`/api/citas/${id}`);
  }

  crear(datos: DatosCita): Observable<Cita> {
    return this.http.post<Cita>('/api/citas', datos);
  }

  actualizar(id: number, datos: DatosCita): Observable<Cita> {
    return this.http.put<Cita>(`/api/citas/${id}`, datos);
  }

  completar(id: number): Observable<Cita> {
    return this.http.patch<Cita>(`/api/citas/${id}/completar`, {});
  }
}
