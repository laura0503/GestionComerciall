import { formatDate } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';

import { ClientesApi } from '../../../clientes/data/clientes-api';
import { Cliente } from '../../../clientes/models/cliente';
import { ProyectosApi } from '../../data/proyectos-api';
import { DatosProyecto } from '../../models/proyecto';

// "2026-12-23": el mismo formato que da el input de fecha (solo números: el idioma da igual)
const hoy = () => formatDate(new Date(), 'yyyy-MM-dd', 'en-US');

// las fechas "yyyy-MM-dd" se pueden comparar como texto
function noPasada(control: AbstractControl): ValidationErrors | null {
  return control.value && control.value < hoy() ? { pasada: true } : null;
}

@Component({
  selector: 'app-nuevo-proyecto',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './nuevo-proyecto.html',
  styleUrl: './nuevo-proyecto.css',
})
export class NuevoProyecto implements OnInit {
  private readonly api = inject(ProyectosApi);
  private readonly clientesApi = inject(ClientesApi);
  private readonly router = inject(Router);

  protected readonly hoy = hoy(); // para el min del calendario

  // los números empiezan en null: el campo sale vacío, no con un 0
  protected readonly formulario = inject(FormBuilder).group({
    titulo: ['', Validators.required],
    presupuesto: [null as number | null, [Validators.required, Validators.min(0)]],
    fechaEntrega: ['', noPasada],
    clienteId: [null as number | null, Validators.required],
  });

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly enviando = signal(false);

  ngOnInit(): void {
    this.clientesApi.listar().subscribe({
      next: (pagina) => this.clientes.set(pagina.contenido),
      error: () => this.error.set('No se han podido cargar los clientes'),
    });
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
    };

    this.api.crear(datos).subscribe({
      next: () => this.router.navigate(['/proyectos']),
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
