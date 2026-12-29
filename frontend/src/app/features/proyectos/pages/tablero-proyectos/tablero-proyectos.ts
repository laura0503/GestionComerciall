import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AuthService } from '../../../../core/auth/auth.service';
import { ProyectosApi } from '../../data/proyectos-api';
import { Fase, Proyecto } from '../../models/proyecto';
import { TarjetaProyecto } from '../../ui/tarjeta-proyecto/tarjeta-proyecto';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';

// columnas del tablero, en el orden en que avanza un proyecto
const COLUMNAS: { fase: Fase; titulo: string }[] = [
  { fase: 'IDEA', titulo: 'Idea' },
  { fase: 'DISENO', titulo: 'Diseño' },
  { fase: 'COMPRAS', titulo: 'Compras' },
  { fase: 'OBRA', titulo: 'Obra' },
];

// las dos cajas de abajo: proyectos que ya no están en marcha
const CERRADOS: { fase: Fase; titulo: string }[] = [
  { fase: 'ENTREGADO', titulo: 'Entregados' },
  { fase: 'CANCELADO', titulo: 'Cancelados' },
];

@Component({
  selector: 'app-tablero-proyectos',
  imports: [
    CurrencyPipe,
    RouterLink,
    MatButtonModule,
    CdkDropListGroup,
    CdkDropList,
    CdkDrag,
    TarjetaProyecto,
  ],
  templateUrl: './tablero-proyectos.html',
  styleUrl: './tablero-proyectos.css',
})
export class TableroProyectos implements OnInit {
  private readonly api = inject(ProyectosApi);
  protected readonly auth = inject(AuthService);

  protected readonly proyectos = signal<Proyecto[] | null>(null); // null = cargando
  protected readonly error = signal(false);

  // cada columna con sus proyectos
  protected readonly columnas = computed(() =>
    COLUMNAS.map((columna) => ({ ...columna, proyectos: this.deFase(columna.fase) })),
  );
  protected readonly cerrados = computed(() =>
    CERRADOS.map((caja) => ({ ...caja, proyectos: this.deFase(caja.fase) })),
  );

  // lo que suman los proyectos en marcha (sin entregados ni cancelados)
  protected readonly total = computed(() =>
    this.columnas()
      .flatMap((columna) => columna.proyectos) // junta todas las columnas en una sola lista
      .reduce((suma, proyecto) => suma + proyecto.presupuesto, 0),
  );

  ngOnInit(): void {
    this.api.listar().subscribe({
      next: (pagina) => this.proyectos.set(pagina.contenido),
      error: () => this.error.set(true),
    });
  }

  // al soltar un pósit en otra columna: se mueve ya y luego se avisa al backend
  protected mover(evento: CdkDragDrop<Fase>): void {
    const proyecto: Proyecto = evento.item.data;
    const fase = evento.container.data;
    if (proyecto.fase === fase) return;

    this.cambiarFaseEnLista(proyecto.id, fase);
    this.api.cambiarFase(proyecto.id, fase).subscribe({
      error: () => {
        this.cambiarFaseEnLista(proyecto.id, proyecto.fase); // vuelve a su columna
        this.error.set(true);
      },
    });
  }

  private cambiarFaseEnLista(id: number, fase: Fase): void {
    this.proyectos.update((lista) =>
      (lista ?? []).map((p) => (p.id === id ? { ...p, fase } : p)),
    );
  }

  private deFase(fase: Fase): Proyecto[] {
    return (this.proyectos() ?? []).filter((proyecto) => proyecto.fase === fase);
  }
}