import { Component, OnInit, inject, signal } from '@angular/core';

import { ClientesApi } from '../../data/clientes-api';
import { Cliente } from '../../models/cliente';

@Component({
  selector: 'app-lista-clientes',
  templateUrl: './lista-clientes.html',
  styleUrl: './lista-clientes.css',
})
export class ListaClientes implements OnInit {
  private readonly api = inject(ClientesApi);

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal(false);

  ngOnInit(): void { // OnInit: se ejecuta al iniciar el componente
    this.api.listar().subscribe({
      next: (pagina) => {
        this.clientes.set(pagina.contenido);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set(true);
        this.cargando.set(false);
      },
    });
  }
}