import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Pagina } from '../../../shared/models/pagina';
import { Cliente } from '../models/cliente';

@Injectable({ providedIn: 'root' })
export class ClientesApi {
  private readonly http = inject(HttpClient);

  // con el nombre vacío, devuelve todos
  buscar(nombre: string, page: number): Observable<Pagina<Cliente>> {
    return this.http.get<Pagina<Cliente>>('/api/empresas/buscar', {
      params: { nombre, page, size: 20 },
    });
  }
}