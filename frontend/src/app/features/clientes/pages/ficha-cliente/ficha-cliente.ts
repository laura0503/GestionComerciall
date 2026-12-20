import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { ClientesApi } from '../../data/clientes-api';
import { Cliente } from '../../models/cliente';

@Component({
  selector: 'app-ficha-cliente',
  imports: [RouterLink],
  templateUrl: './ficha-cliente.html',
  styleUrl: './ficha-cliente.css',
})
export class FichaCliente implements OnInit {
  private readonly api = inject(ClientesApi);
  private readonly ruta = inject(ActivatedRoute); // la URL en la que estamos

  protected readonly cliente = signal<Cliente | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    // /clientes/7 → 7, como un @PathVariable
    const id = Number(this.ruta.snapshot.paramMap.get('id'));

    this.api.buscarPorId(id).subscribe({
      next: (cliente) => this.cliente.set(cliente),
      error: (err: HttpErrorResponse) =>
        this.error.set(
          err.status === 404 || err.status === 400
            ? 'Este cliente no existe'
            : 'No se ha podido cargar el cliente, inténtalo más tarde',
        ),
    });
  }
}