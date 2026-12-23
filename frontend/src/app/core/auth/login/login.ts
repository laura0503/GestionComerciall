import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Habitacion } from '../../../shared/habitacion/habitacion';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-login',
 imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, Habitacion],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  // valor inicial '' y sus validaciones
  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  protected readonly error = signal<string | null>(null);
  protected readonly enviando = signal(false);

  protected entrar(): void {
    if (this.formulario.invalid) return; // si falta algo, no llama al backend
    this.enviando.set(true);
    this.error.set(null);

    this.auth.login(this.formulario.getRawValue()).subscribe({
      next: () => this.router.navigate(['/proyectos']),
      error: (err: HttpErrorResponse) => {
        this.enviando.set(false);
        this.error.set(this.mensajeDe(err.status));
      },
    });
  }

  private mensajeDe(status: number): string {
    switch (status) {
      case 401: return 'Email o contraseña incorrectos';
      case 403: return 'Tu usuario está desactivado';
      default: return 'No se ha podido iniciar sesión, inténtalo más tarde';
    }
  }
}
