import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';

import { NOMBRE_ROL, Rol } from '../../../../core/auth/auth.models';
import { AuthService } from '../../../../core/auth/auth.service';
import { EquipoApi } from '../../data/equipo-api';
import { Persona } from '../../models/persona';

@Component({
  selector: 'app-lista-equipo',
  imports: [RouterLink],
  templateUrl: './lista-equipo.html',
  styleUrl: './lista-equipo.css',
})
export class ListaEquipo implements OnInit {
  private readonly api = inject(EquipoApi);
  protected readonly auth = inject(AuthService);

  protected readonly nombreRol = NOMBRE_ROL;
  protected readonly roles = Object.keys(NOMBRE_ROL) as Rol[];

  protected readonly personas = signal<Persona[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal(false);
  // el fallo al cambiar a alguien sale en su fila
  protected readonly errorFila = signal<{ id: number; mensaje: string } | null>(null);

  ngOnInit(): void {
    this.api.listar().subscribe({
      next: (pagina) => {
        this.personas.set(pagina.contenido);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set(true);
        this.cargando.set(false);
      },
    });
  }

  protected cambiarRol(persona: Persona, desplegable: HTMLSelectElement): void {
    this.guardar(persona, this.api.cambiarRol(persona.id, desplegable.value as Rol), () => {
      desplegable.value = persona.rol; // si falla, vuelve al rol que tenía
    });
  }

  protected cambiarActivo(persona: Persona): void {
    this.guardar(persona, this.api.cambiarActivo(persona.id, !persona.activo));
  }

  // lanza el cambio y pone en la lista lo que responde el backend
  private guardar(persona: Persona, peticion: Observable<Persona>, alFallar = () => {}): void {
    this.errorFila.set(null);
    peticion.subscribe({
      next: (guardada) =>
        this.personas.update((lista) => lista.map((p) => (p.id === guardada.id ? guardada : p))),
      error: (err: HttpErrorResponse) => {
        alFallar();
        const mensaje = err.error?.mensaje ?? 'No se ha podido guardar el cambio';
        this.errorFila.set({ id: persona.id, mensaje });
      },
    });
  }
}
