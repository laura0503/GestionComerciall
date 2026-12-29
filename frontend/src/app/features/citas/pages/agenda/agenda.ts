import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EMPTY, catchError, switchMap } from 'rxjs';

import { AuthService } from '../../../../core/auth/auth.service';
import { ClientesApi } from '../../../clientes/data/clientes-api';
import { nombreCorto } from '../../../equipo/models/persona';
import { CitasApi } from '../../data/citas-api';
import { clave, mesDe, semanaDe, sumarDias } from '../../fechas';
import { Cita, NOMBRE_TIPO_CITA, TipoCita } from '../../models/cita';

// horas que se ven siempre en la semana; si hay una cita antes o después, se amplía
const PRIMERA_HORA = 9;
const ULTIMA_HORA = 19;
const MAXIMO_POR_DIA = 3; // en el mes: el resto sale como "+2 más"

@Component({
  selector: 'app-agenda',
  imports: [DatePipe, RouterLink],
  templateUrl: './agenda.html',
  styleUrl: './agenda.css',
})
export class Agenda {
  private readonly api = inject(CitasApi);
  protected readonly auth = inject(AuthService);

  protected readonly vista = signal<'semana' | 'mes'>('semana');
  // la semana o el mes que se ve es el de este día: hoy, o el de la URL al volver de crear una cita
  protected readonly dia = signal(this.diaDeLaUrl() ?? new Date());

  private readonly citas = signal<Cita[]>([]);
  protected readonly error = signal(false);

  // "Mis citas": solo las que lleva quien ha entrado
  protected readonly soloMias = signal(false);
  private readonly visibles = computed(() =>
    this.soloMias() ? this.citas().filter((cita) => cita.responsable === this.auth.email()) : this.citas(),
  );
  private readonly nombres = signal(new Map<number, string>()); // id del cliente → nombre

  protected readonly nombreCorto = nombreCorto;
  protected readonly nombreTipo = NOMBRE_TIPO_CITA;
  protected readonly tipos = Object.keys(NOMBRE_TIPO_CITA) as TipoCita[];
  protected readonly maximo = MAXIMO_POR_DIA;
  protected readonly clave = clave;
  protected readonly hoy = clave(new Date());

  // una semana = una fila; un mes = 4, 5 o 6 filas
  protected readonly semanas = computed(() =>
    this.vista() === 'semana' ? [semanaDe(this.dia())] : mesDe(this.dia()),
  );
  protected readonly primero = computed(() => this.semanas()[0][0]);
  protected readonly ultimo = computed(() => this.semanas().at(-1)![6]);

  protected readonly horas = computed(() => {
    const conCita = this.visibles().map((cita) => this.horaDe(cita));
    const desde = Math.min(PRIMERA_HORA, ...conCita);
    const hasta = Math.max(ULTIMA_HORA, ...conCita);
    return Array.from({ length: hasta - desde + 1 }, (_, i) => desde + i);
  });

  constructor() {
    // al cambiar de semana, de mes o de vista se piden las citas de los días que se ven.
    // switchMap: si se pasa deprisa, solo cuenta la última petición
    toObservable(computed(() => ({ desde: clave(this.primero()), hasta: clave(this.ultimo()) })))
      .pipe(
        switchMap(({ desde, hasta }) => {
          this.error.set(false);
          return this.api.entre(desde, hasta).pipe(
            catchError(() => {
              this.citas.set([]);
              this.error.set(true);
              return EMPTY;
            }),
          );
        }),
        takeUntilDestroyed(), // al salir de la pantalla deja de escuchar
      )
      .subscribe((citas) => this.citas.set(citas));

    // la cita solo trae el id del cliente. Si esto falla, la agenda se ve igual, sin los nombres
    inject(ClientesApi)
      .listar()
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: (pagina) => this.nombres.set(new Map(pagina.contenido.map((c) => [c.id, c.nombre]))),
        error: () => {},
      });
  }

  // las citas de ese día (ya vienen ordenadas por hora)
  protected citasDe(dia: Date): Cita[] {
    return this.visibles().filter((cita) => cita.fecha.startsWith(clave(dia)));
  }

  protected citasDeHora(dia: Date, hora: number): Cita[] {
    return this.citasDe(dia).filter((cita) => this.horaDe(cita) === hora);
  }

  protected clienteDe(cita: Cita): string {
    return this.nombres().get(cita.clienteId) ?? `Cliente ${cita.clienteId}`;
  }

  // -1 = atrás, 1 = adelante: una semana o un mes, según lo que se esté viendo
  protected mover(sentido: 1 | -1): void {
    this.dia.update((dia) =>
      this.vista() === 'semana'
        ? sumarDias(dia, 7 * sentido)
        : new Date(dia.getFullYear(), dia.getMonth() + sentido, 1),
    );
  }

  protected irAHoy(): void {
    this.dia.set(new Date());
  }

  // al pinchar un día del mes se abre su semana
  protected verSemana(dia: Date): void {
    this.dia.set(dia);
    this.vista.set('semana');
  }

  protected esDeOtroMes(dia: Date): boolean {
    return dia.getMonth() !== this.dia().getMonth();
  }

  // lo que se lleva el formulario al pinchar un hueco
  protected hueco(dia: Date, hora: number): { fecha: string; hora: string } {
    return { fecha: clave(dia), hora: `${String(hora).padStart(2, '0')}:00` }; // 9 → "09:00"
  }

  // /citas?dia=2027-01-05
  private diaDeLaUrl(): Date | null {
    const dia = new Date(`${inject(ActivatedRoute).snapshot.queryParamMap.get('dia')}T00:00`);
    return isNaN(dia.getTime()) ? null : dia;
  }

  private horaDe(cita: Cita): number {
    return Number(cita.fecha.slice(11, 13)); // "2027-01-05T10:00:00" → 10
  }
}
