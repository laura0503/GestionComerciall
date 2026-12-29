import { formatDate } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { Importe } from '../../../../shared/importe/importe';
import { ClientesApi } from '../../../clientes/data/clientes-api';
import { Cliente } from '../../../clientes/models/cliente';
import { ContactosApi } from '../../../contactos/data/contactos-api';
import { Contacto } from '../../../contactos/models/contacto';
import { ProyectosApi } from '../../data/proyectos-api';
import { DatosProyecto } from '../../models/proyecto';

// "2026-12-23": el mismo formato que da el input de fecha (solo números: el idioma da igual)
const hoy = () => formatDate(new Date(), 'yyyy-MM-dd', 'en-US');

// las fechas "yyyy-MM-dd" se pueden comparar como texto
function noPasada(control: AbstractControl): ValidationErrors | null {
  return control.value && control.value < hoy() ? { pasada: true } : null;
}

// el mismo formulario para crear (/proyectos/nuevo) y para editar (/proyectos/7/editar)
@Component({
  selector: 'app-formulario-proyecto',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    Importe,
  ],
  templateUrl: './formulario-proyecto.html',
  styleUrl: './formulario-proyecto.css',
})
export class FormularioProyecto implements OnInit {
  private readonly api = inject(ProyectosApi);
  private readonly clientesApi = inject(ClientesApi);
  private readonly contactosApi = inject(ContactosApi);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  // con id en la URL se edita ese proyecto; sin él, se crea uno nuevo
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id')) || null;
  protected readonly editando = this.id !== null;

  protected readonly hoy = hoy(); // para el min del calendario

  // los números empiezan en null: el campo sale vacío, no con un 0
  protected readonly formulario = inject(FormBuilder).group({
    titulo: ['', Validators.required],
    presupuesto: [null as number | null, [Validators.required, Validators.min(0)]],
    fechaEntrega: ['', noPasada],
    clienteId: [null as number | null, Validators.required],
    contactoId: [null as number | null], // opcional
  });

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly contactos = signal<Contacto[]>([]); // los del cliente elegido
  protected readonly error = signal<string | null>(null);
  protected readonly enviando = signal(false);

  ngOnInit(): void {
    this.clientesApi.listar().subscribe({
      next: (pagina) => this.clientes.set(pagina.contenido),
      error: () => this.error.set('No se han podido cargar los clientes'),
    });

    // al cambiar de cliente, el contacto de antes ya no vale: se vacía y se cargan los suyos
    this.formulario.controls.clienteId.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((clienteId) => {
        this.formulario.controls.contactoId.setValue(null);
        this.cargarContactos(clienteId);
      });

    if (this.editando) {
      this.cargarProyecto(this.id!);
    }
  }

  protected guardar(): void {
    if (this.formulario.invalid) return;
    this.enviando.set(true);
    this.error.set(null);

    const valores = this.formulario.getRawValue();
    const datos: DatosProyecto = {
      titulo: valores.titulo!,
      presupuesto: valores.presupuesto!,
      fechaEntrega: valores.fechaEntrega || null, // '' → null, el backend no entiende ''
      clienteId: valores.clienteId!,
      contactoId: valores.contactoId,
    };

    const peticion = this.editando ? this.api.actualizar(this.id!, datos) : this.api.crear(datos);
    peticion.subscribe({
      // al editar se vuelve a su ficha; al crear, al tablero
      next: () => this.router.navigate(this.editando ? ['/proyectos', this.id] : ['/proyectos']),
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.mostrarErrores(err);
      },
    });
  }

  protected mensajeDe(campo: keyof DatosProyecto): string {
    const control = this.formulario.controls[campo];
    if (control.hasError('servidor')) return control.getError('servidor');
    if (control.hasError('min')) return 'El presupuesto no puede ser negativo';
    if (control.hasError('pasada')) return 'La fecha de entrega no puede ser anterior a hoy';
    return 'Este campo es obligatorio';
  }

  // rellena el formulario con lo que tiene el proyecto
  private cargarProyecto(id: number): void {
    // un proyecto ya empezado puede tener una fecha pasada (el backend también lo permite al editar)
    this.formulario.controls.fechaEntrega.clearValidators();

    this.api.buscarPorId(id).subscribe({
      next: (proyecto) => {
        // emitEvent: false → no salta el valueChanges de clienteId, que vaciaría el contacto
        this.formulario.setValue(
          {
            titulo: proyecto.titulo,
            presupuesto: proyecto.presupuesto,
            fechaEntrega: proyecto.fechaEntrega ?? '',
            clienteId: proyecto.clienteId,
            contactoId: proyecto.contactoId,
          },
          { emitEvent: false },
        );
        this.cargarContactos(proyecto.clienteId);
      },
      error: () => this.error.set('No se ha podido cargar el proyecto'),
    });
  }

  private cargarContactos(clienteId: number | null): void {
    this.contactos.set([]);
    if (clienteId === null) return;
    this.contactosApi.listarPorCliente(clienteId).subscribe({
      next: (contactos) => this.contactos.set(contactos),
      error: () => this.contactos.set([]), // sin contactos se puede guardar igual
    });
  }

  private mostrarErrores(err: HttpErrorResponse): void {
    const errores: Record<string, string> | undefined = err.error?.errores;
    if (!errores) {
      // un 400 sin campos trae el motivo en "mensaje"
      this.error.set(err.status === 400 && err.error?.mensaje
        ? err.error.mensaje
        : 'No se ha podido guardar el proyecto, inténtalo más tarde');
      return;
    }
    for (const [campo, mensaje] of Object.entries(errores)) {
      this.formulario.get(campo)?.setErrors({ servidor: mensaje });
    }
  }
}
