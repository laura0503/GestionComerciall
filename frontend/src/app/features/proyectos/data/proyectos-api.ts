import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DatosProyecto, Fase, Proyecto } from '../models/proyecto';
import { Pagina } from '../../../shared/models/pagina';

@Injectable({ providedIn: 'root' })
export class ProyectosApi {
  private readonly http = inject(HttpClient);

  // sin paginar: un cliente tiene pocos proyectos
  listarPorCliente(clienteId: number): Observable<Proyecto[]> {
    return this.http.get<Proyecto[]>(`/api/clientes/${clienteId}/proyectos`);

  }
  
  // para el tablero: todos de golpe (100 es el máximo del backend)
  listar(): Observable<Pagina<Proyecto>> {
    return this.http.get<Pagina<Proyecto>>('/api/proyectos', { params: { size: 100 } });
  }

    crear(datos: DatosProyecto): Observable<Proyecto> {
    return this.http.post<Proyecto>('/api/proyectos', datos);
  }

  // PUT: cambia los datos; la fase no se envía y se queda la que tenía
  actualizar(id: number, datos: DatosProyecto): Observable<Proyecto> {
    return this.http.put<Proyecto>(`/api/proyectos/${id}`, datos);
  }

  cambiarFase(id: number, fase: Fase): Observable<Proyecto> {
    return this.http.patch<Proyecto>(`/api/proyectos/${id}/fase`, { fase });
  }
  buscarPorId(id: number): Observable<Proyecto> {
    return this.http.get<Proyecto>(`/api/proyectos/${id}`);
  }
}   