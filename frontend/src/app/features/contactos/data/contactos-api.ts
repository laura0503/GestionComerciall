import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Contacto } from '../models/contacto';

@Injectable({ providedIn: 'root' })
export class ContactosApi {
  private readonly http = inject(HttpClient);

  // sin paginar: un cliente tiene pocos contactos
  listarPorCliente(clienteId: number): Observable<Contacto[]> {
    return this.http.get<Contacto[]>(`/api/clientes/${clienteId}/contactos`);
  }
}