import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { ClientesApi } from '../../../clientes/data/clientes-api';
import { Cliente } from '../../../clientes/models/cliente';
import { NOMBRE_ROL } from '../../../../core/auth/auth.models';
import { EquipoApi } from '../../../equipo/data/equipo-api';
import { PersonaEquipo } from '../../../equipo/models/persona';
import { CitasApi } from '../../data/citas-api';
import { DatosCita, NOMBRE_TIPO_CITA, TipoCita } from '../../models/cita';

// el mismo formulario para crear (/citas/nueva) y para editar (/citas/7/editar)
@Component({
  selector: 'app-formulario-cita',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  templateUrl: './formulario-cita.html',
  styleUrl: './formulario-cita.css',
})
export class FormularioCita implements OnInit {
  private readonly api = inject(CitasApi);
  private readonly clientesApi = inject(ClientesApi);
  private readonly equipoApi = inject(EquipoApi);
  private readonly router = inject(Router);
  private readonly ruta = inject(ActivatedRoute).snapshot;
  // lo que viene del hueco: /citas/nueva?fecha=2027-01-05&hora=10:00 (y &cliente=7 si se acaba de crear)
  private readonly url = this.ruta.queryParamMap;

  // con id en la URL se edita esa cita; sin él, se crea una nueva
  protected readonly id = Number(this.ruta.paramMap.get('id')) || null;
  protected readonly editando = this.id !== null;

  protected readonly nombreTipo = NOMBRE_TIPO_CITA;
  protected readonly nombreRol = NOMBRE_ROL;
  protected readonly tipos = Object.keys(NOMBRE_TIPO_CITA) as TipoCita[];

  protected readonly formulario = inject(FormBuilder).group({
    clienteId: [Number(this.url.get('cliente')) || null, Validators.required],
    tipo: ['VISITA' as TipoCita, Validators.required],
    asunto: ['', Validators.required],
    fecha: [this.url.get('fecha') ?? '', Validators.required],
    hora: [this.url.get('hora') ?? '', Validators.required],
    responsable: [null as string | null], // opcional: null = sin asignar
    descripcion: [''], // opcional
  });

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly equipo = signal<PersonaEquipo[]>([]);
  // quien tenía la cita, si ya no está activo: tiene que salir en la lista o parecería sin asignar
  private readonly asignada = signal<string | null>(null);
  protected readonly fueraDelEquipo = computed(() => {
    const email = this.asignada();
    return email && !this.equipo().some((persona) => persona.email === email) ? email : null;
  });
  protected readonly error = signal<string | null>(null);
  protected readonly enviando = signal(false);
  protected readonly hecha = signal(false);

  ngOnInit(): void {
    this.clientesApi.listar().subscribe({
      next: (pagina) => this.clientes.set(pagina.contenido),
      error: () => this.error.set('No se han podido cargar los clientes'),
    });
    this.equipoApi.activos().subscribe({
      next: (equipo) => this.equipo.set(equipo),
      error: () => this.error.set('No se ha podido cargar el equipo'),
    });
    if (this.id !== null) this.cargarCita(this.id);
  }

  protected guardar(): void {
    if (this.formulario.invalid) return;
    this.enviando.set(true);
    this.error.set(null);

    const { fecha, hora, ...valores } = this.formulario.getRawValue();
    const datos: DatosCita = {
      clienteId: valores.clienteId!,
      tipo: valores.tipo!,
      asunto: valores.asunto!,
      fecha: `${fecha}T${hora}:00`, // el backend lo quiere junto: "2027-01-05T10:00:00"
      descripcion: valores.descripcion || null,
      responsable: valores.responsable,
    };

    const peticion = this.id === null ? this.api.crear(datos) : this.api.actualizar(this.id, datos);
    peticion.subscribe({
      // vuelve a la semana de la cita, para verla puesta
      next: () => this.router.navigate(['/citas'], { queryParams: { dia: fecha } }),
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.mostrarErrores(err);
      },
    });
  }

  // se guarda al momento y se queda en la pantalla: así no se pierde lo que se esté cambiando
  protected marcarHecha(): void {
    this.enviando.set(true);
    this.error.set(null);
    this.api.completar(this.id!).subscribe({
      next: () => {
        this.hecha.set(true);
        this.enviando.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        // 409 = ya la había marcado otra persona
        if (err.status === 409) this.hecha.set(true);
        else this.error.set('No se ha podido marcar como hecha, inténtalo más tarde');
      },
    });
  }

  protected mensajeDe(campo: keyof typeof this.formulario.controls): string {
    return this.formulario.controls[campo].getError('servidor') ?? 'Este campo es obligatorio';
  }

  // rellena el formulario con lo que tiene la cita
  private cargarCita(id: number): void {
    this.api.buscarPorId(id).subscribe({
      next: (cita) => {
        this.hecha.set(cita.completada);
        this.asignada.set(cita.responsable);
        this.formulario.setValue({
          clienteId: cita.clienteId,
          tipo: cita.tipo,
          asunto: cita.asunto,
          fecha: cita.fecha.slice(0, 10), // "2027-01-05T10:00:00" → "2027-01-05"
          hora: cita.fecha.slice(11, 16), // → "10:00"
          responsable: cita.responsable,
          descripcion: cita.descripcion ?? '',
        });
      },
      error: (err: HttpErrorResponse) =>
        this.error.set(err.status === 404 ? 'Esta cita no existe' : 'No se ha podido cargar la cita'),
    });
  }

  private mostrarErrores(err: HttpErrorResponse): void {
    // un 400 sin campos es "El cliente 7 no existe": va en el campo del cliente
    const errores: Record<string, string> | undefined =
      err.error?.errores ?? (err.status === 400 && err.error?.mensaje ? { clienteId: err.error.mensaje } : undefined);
    if (!errores) {
      this.error.set('No se ha podido guardar la cita, inténtalo más tarde');
      return;
    }
    for (const [campo, mensaje] of Object.entries(errores)) {
      const control = this.formulario.get(campo);
      control?.setErrors({ servidor: mensaje });
      control?.markAsTouched(); // si no, Material no enseña el error
    }
  }
}
