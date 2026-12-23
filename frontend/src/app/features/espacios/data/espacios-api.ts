import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DatosEspacio, Espacio } from '../models/espacio';

@Injectable({ providedIn: 'root' })
export class EspaciosApi {
  private readonly http = inject(HttpClient);

  // los espacios cuelgan del proyecto: /api/proyectos/7/espacios
  private url(proyectoId: number): string {
    return `/api/proyectos/${proyectoId}/espacios`;
  }

  listar(proyectoId: number): Observable<Espacio[]> {
    return this.http.get<Espacio[]>(this.url(proyectoId));
  }

  crear(proyectoId: number, datos: DatosEspacio): Observable<Espacio> {
    return this.http.post<Espacio>(this.url(proyectoId), datos);
  }

  actualizar(proyectoId: number, id: number, datos: DatosEspacio): Observable<Espacio> {
    return this.http.put<Espacio>(`${this.url(proyectoId)}/${id}`, datos);
  }

  borrar(proyectoId: number, id: number): Observable<void> {
    return this.http.delete<void>(`${this.url(proyectoId)}/${id}`);
  }
}
