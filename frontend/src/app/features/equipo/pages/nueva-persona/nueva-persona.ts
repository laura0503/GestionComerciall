import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';

import { NOMBRE_ROL, Rol } from '../../../../core/auth/auth.models';
import { EquipoApi } from '../../data/equipo-api';
import { DatosPersona } from '../../models/persona';

@Component({
  selector: 'app-nueva-persona',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  templateUrl: './nueva-persona.html',
  styleUrl: './nueva-persona.css',
})
export class NuevaPersona {
  private readonly api = inject(EquipoApi);
  private readonly router = inject(Router);

  protected readonly nombreRol = NOMBRE_ROL;
  protected readonly roles = Object.keys(NOMBRE_ROL) as Rol[];

  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    rol: ['MONTADOR' as Rol, Validators.required], // el de menos permisos, como en el backend
  });

  protected readonly error = signal<string | null>(null);
  protected readonly enviando = signal(false);

  protected guardar(): void {
    if (this.formulario.invalid) return;
    this.enviando.set(true);
    this.error.set(null);

    this.api.crear(this.formulario.getRawValue()).subscribe({
      next: () => this.router.navigate(['/equipo']),
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.mostrarErrores(err);
      },
    });
  }

  protected mensajeDe(campo: keyof DatosPersona): string {
    const control = this.formulario.controls[campo];
    if (control.hasError('servidor')) return control.getError('servidor');
    if (control.hasError('email')) return 'El email no tiene un formato válido';
    if (control.hasError('minlength')) return 'Tiene que tener al menos 8 caracteres';
    return 'Este campo es obligatorio';
  }

  private mostrarErrores(err: HttpErrorResponse): void {
    // 409 = ya hay alguien con ese email: el error va en su campo
    const errores: Record<string, string> | undefined =
      err.status === 409 ? { email: err.error?.mensaje ?? 'Ese email ya está en uso' } : err.error?.errores;
    if (!errores) {
      this.error.set('No se ha podido guardar, inténtalo más tarde');
      return;
    }
    for (const [campo, mensaje] of Object.entries(errores)) {
      this.formulario.get(campo)?.setErrors({ servidor: mensaje });
    }
  }
}
