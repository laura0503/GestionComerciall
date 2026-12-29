import { Component, OnInit, inject, signal } from '@angular/core';
import { EMPTY, Subject, catchError, debounceTime, distinctUntilChanged, startWith, switchMap } from 'rxjs';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ClientesApi } from '../../data/clientes-api';
import { Cliente } from '../../models/cliente';

@Component({
  selector: 'app-lista-clientes',
  templateUrl: './lista-clientes.html',
  styleUrl: './lista-clientes.css',
    imports: [RouterLink],
})
export class ListaClientes implements OnInit {
  private readonly api = inject(ClientesApi);
  protected readonly auth = inject(AuthService);
  private readonly texto = new Subject<string>(); // lo que se va escribiendo
    private readonly cambioPagina = new Subject<number>(); // la página que se pide

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal(false);
    protected readonly pagina = signal(0); // el backend empieza a contar en 0
  protected readonly totalPaginas = signal(0);

    ngOnInit(): void {
    this.texto
      .pipe(
        debounceTime(300), // espera a que pare de escribir
        startWith(''), // al abrir, todos los clientes
        distinctUntilChanged(), // si el texto no cambia, no repite
        switchMap((nombre) =>
          this.cambioPagina.pipe(
            startWith(0), // cada búsqueda nueva empieza en la primera página
            switchMap((pagina) => this.pedir(nombre, pagina)),
          ),
        ),
      )
      .subscribe((respuesta) => {
        this.clientes.set(respuesta.contenido);
        this.pagina.set(respuesta.pagina);
        this.totalPaginas.set(respuesta.totalPaginas);
        this.error.set(false);
        this.cargando.set(false);
      });
  }

  protected buscar(nombre: string): void {
    this.texto.next(nombre.trim());
  }

   protected irA(pagina: number): void {
    this.cambioPagina.next(pagina);
  }


   private pedir(nombre: string, pagina: number) {
    return this.api.buscar(nombre, pagina).pipe(
      catchError(() => {
        this.error.set(true);
        this.cargando.set(false);
        return EMPTY; // así el buscador sigue vivo tras un fallo
      }),
    );
  }
}