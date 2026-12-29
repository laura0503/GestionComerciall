import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';

import { AuthService } from '../../../../core/auth/auth.service';
import { Habitacion } from '../../../../shared/habitacion/habitacion';
import { paletaDe } from '../../../../shared/habitacion/paleta';
import { EspaciosApi } from '../../data/espacios-api';
import { DatosEspacio, Espacio, NOMBRE_TIPO, TipoEspacio } from '../../models/espacio';

// las 4 partes que se pueden pintar, en el orden en que salen
type Parte = 'pared' | 'suelo' | 'muebles' | 'detalles';
const PARTES: { parte: Parte; nombre: string }[] = [
  { parte: 'pared', nombre: 'Pared' },
  { parte: 'suelo', nombre: 'Suelo' },
  { parte: 'muebles', nombre: 'Muebles' },
  { parte: 'detalles', nombre: 'Detalles' },
];

// los espacios de un proyecto: dibujo grande del elegido, pestañas, colores y "añadir espacio"
@Component({
  selector: 'app-espacios-proyecto',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    Habitacion,
  ],
  templateUrl: './espacios-proyecto.html',
  styleUrl: './espacios-proyecto.css',
})
export class EspaciosProyecto implements OnInit {
  private readonly api = inject(EspaciosApi);
  protected readonly auth = inject(AuthService);

  readonly proyectoId = input.required<number>();

  protected readonly espacios = signal<Espacio[] | null>(null); // null = cargando
  protected readonly elegidoId = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly anadiendo = signal(false); // ¿se ve el formulario de añadir?

  protected readonly partes = PARTES;
  protected readonly nombreTipo = NOMBRE_TIPO;
  protected readonly tipos = Object.keys(NOMBRE_TIPO) as TipoEspacio[];

  // el espacio que se ve en grande (el primero si no se ha elegido ninguno)
  protected readonly elegido = computed(() => {
    const espacios = this.espacios() ?? [];
    return espacios.find((e) => e.id === this.elegidoId()) ?? espacios.at(0) ?? null; // at(0): undefined si está vacía
  });

  // sin espacios, el dibujo sale con los colores de su pósit
  protected readonly colores = computed(() => this.elegido() ?? paletaDe(this.proyectoId()));

  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    tipo: ['SALON' as TipoEspacio, Validators.required],
    nombre: '',
  });

  ngOnInit(): void {
    this.api.listar(this.proyectoId()).subscribe({
      next: (espacios) => this.espacios.set(espacios),
      error: () => this.error.set('No se han podido cargar los espacios'),
    });
  }

  protected elegir(espacio: Espacio): void {
    this.elegidoId.set(espacio.id);
  }

  // "Dormitorio de los niños" si tiene nombre; si no, el tipo ("Dormitorio")
  protected titulo(espacio: Espacio): string {
    return espacio.nombre ?? NOMBRE_TIPO[espacio.tipo];
  }

  protected anadir(): void {
    if (this.formulario.invalid) return;
    const { tipo, nombre } = this.formulario.getRawValue();
    this.error.set(null);

    this.api.crear(this.proyectoId(), { tipo, nombre: nombre || null }).subscribe({
      next: (nuevo) => {
        this.espacios.update((lista) => [...(lista ?? []), nuevo]); // al final, como en el backend
        this.elegidoId.set(nuevo.id); // se ve el nuevo
        this.anadiendo.set(false);
        this.formulario.reset();
      },
      error: () => this.error.set('No se ha podido añadir el espacio'),
    });
  }

  // al elegir un color en el selector del navegador se guarda ese espacio con los 4 colores
  protected pintar(espacio: Espacio, parte: Parte, evento: Event): void {
    const color = (evento.target as HTMLInputElement).value; // "#a1b2c3"
    const datos: DatosEspacio = {
      tipo: espacio.tipo,
      nombre: espacio.nombre,
      pared: espacio.pared,
      suelo: espacio.suelo,
      muebles: espacio.muebles,
      detalles: espacio.detalles,
      [parte]: color, // solo cambia esta parte
    };
    this.error.set(null);

    this.api.actualizar(this.proyectoId(), espacio.id, datos).subscribe({
      next: (cambiado) =>
        this.espacios.update((lista) =>
          (lista ?? []).map((e) => (e.id === cambiado.id ? cambiado : e)),
        ),
      error: () => this.error.set('No se ha podido guardar el color'),
    });
  }
}
