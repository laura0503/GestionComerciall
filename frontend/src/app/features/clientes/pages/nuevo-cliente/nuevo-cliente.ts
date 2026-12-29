import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { ClientesApi } from '../../data/clientes-api';
import { Cliente, DatosCliente } from '../../models/cliente';

@Component({
  selector: 'app-nuevo-cliente',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './nuevo-cliente.html',
  styleUrl: './nuevo-cliente.css',
})
export class NuevoCliente {
  private readonly api = inject(ClientesApi);
  private readonly router = inject(Router);
  // si se viene de crear una cita: { paraCita, fecha, hora }
  private readonly url = inject(ActivatedRoute).snapshot.queryParams;

  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    nombre: ['', Validators.required],
    telefono: '',
    email: ['', Validators.email],
    provincia: ['', Validators.required],
  });

  protected readonly error = signal<string | null>(null);
  protected readonly enviando = signal(false);

  protected guardar(): void {
    if (this.formulario.invalid) return;
    this.enviando.set(true);
    this.error.set(null);

    this.api.crear(this.formulario.getRawValue()).subscribe({
      next: (cliente) => this.volver(cliente),
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.mostrarErrores(err);
      },
    });
  }

  // desde una cita se vuelve a ella, con el cliente nuevo ya elegido
  private volver(cliente: Cliente): void {
    if (this.url['paraCita']) {
      const { fecha, hora } = this.url;
      this.router.navigate(['/citas/nueva'], { queryParams: { fecha, hora, cliente: cliente.id } });
    } else {
      this.router.navigate(['/clientes']);
    }
  }

  // el mensaje que sale debajo de cada campo
  protected mensajeDe(campo: keyof DatosCliente): string {
    const control = this.formulario.controls[campo];
    if (control.hasError('servidor')) return control.getError('servidor');
    if (control.hasError('email')) return 'El email no tiene un formato válido';
    return 'Este campo es obligatorio';
  }

  // el backend dice qué campos están mal: { errores: { nombre: '...' } }
  private mostrarErrores(err: HttpErrorResponse): void {
    const errores: Record<string, string> | undefined = err.error?.errores;
    if (!errores) {
      this.error.set('No se ha podido guardar el cliente, inténtalo más tarde');
      return;
    }
    for (const [campo, mensaje] of Object.entries(errores)) {
      this.formulario.get(campo)?.setErrors({ servidor: mensaje });
    }
  }
}