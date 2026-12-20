import { Component, OnInit, inject, signal } from '@angular/core';
import { EMPTY, Subject, catchError, debounceTime, distinctUntilChanged, startWith, switchMap } from 'rxjs';

import { ClientesApi } from '../../data/clientes-api';
import { Cliente } from '../../models/cliente';

@Component({
  selector: 'app-lista-clientes',
  templateUrl: './lista-clientes.html',
  styleUrl: './lista-clientes.css',
})
export class ListaClientes implements OnInit {
  private readonly api = inject(ClientesApi);
  private readonly texto = new Subject<string>(); // lo que se va escribiendo

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal(false);

  ngOnInit(): void {
    this.texto
      .pipe(
        debounceTime(300), // espera a que pare de escribir
        startWith(''), // al abrir, todos los clientes
        distinctUntilChanged(), // si el texto no cambia, no repite
        switchMap((nombre) => this.pedir(nombre)),
      )
      .subscribe((pagina) => {
        this.clientes.set(pagina.contenido);
        this.error.set(false);
        this.cargando.set(false);
      });
  }

  protected buscar(nombre: string): void {
    this.texto.next(nombre.trim());
  }

  private pedir(nombre: string) {
    return this.api.buscar(nombre).pipe(
      catchError(() => {
        this.error.set(true);
        this.cargando.set(false);
        return EMPTY; // así el buscador sigue vivo tras un fallo
      }),
    );
  }
}