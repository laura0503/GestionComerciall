import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Pagina } from '../../../shared/models/pagina';
import { Cliente, DatosCliente } from '../models/cliente';

@Injectable({ providedIn: 'root' })
export class ClientesApi {
  private readonly http = inject(HttpClient);

  // con el nombre vacío, devuelve todos
  buscar(nombre: string, page: number): Observable<Pagina<Cliente>> {
    return this.http.get<Pagina<Cliente>>('/api/clientes/buscar', {
      params: { nombre, page, size: 20 },
    });
  }
    crear(datos: DatosCliente): Observable<Cliente> {
    return this.http.post<Cliente>('/api/clientes', datos);
  }
    buscarPorId(id: number): Observable<Cliente> {
    return this.http.get<Cliente>(`/api/clientes/${id}`);
  }

    // para el desplegable del formulario de proyecto (100 es el máximo del backend)
  listar(): Observable<Pagina<Cliente>> {
    return this.http.get<Pagina<Cliente>>('/api/clientes', { params: { size: 100 } });
  }
}