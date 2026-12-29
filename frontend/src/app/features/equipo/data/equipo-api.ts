import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Rol } from '../../../core/auth/auth.models';
import { Pagina } from '../../../shared/models/pagina';
import { DatosPersona, Persona, PersonaEquipo } from '../models/persona';

@Injectable({ providedIn: 'root' })
export class EquipoApi {
  private readonly http = inject(HttpClient);

  // 100 es el máximo del backend: de sobra para un estudio
  listar(): Observable<Pagina<Persona>> {
    return this.http.get<Pagina<Persona>>('/api/usuarios', { params: { size: 100 } });
  }

  // solo quien está activo; lo puede pedir también Diseño
  activos(): Observable<PersonaEquipo[]> {
    return this.http.get<PersonaEquipo[]>('/api/usuarios/equipo');
  }

  crear(datos: DatosPersona): Observable<Persona> {
    return this.http.post<Persona>('/api/auth/registro', datos);
  }

  cambiarRol(id: number, rol: Rol): Observable<Persona> {
    return this.http.patch<Persona>(`/api/usuarios/${id}/rol`, { rol });
  }

  // no se borra a nadie: se desactiva y se conserva su historial
  cambiarActivo(id: number, activo: boolean): Observable<Persona> {
    return this.http.patch<Persona>(`/api/usuarios/${id}/${activo ? 'activar' : 'desactivar'}`, {});
  }
}
