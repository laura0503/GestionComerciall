import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ClientesApi } from '../../../clientes/data/clientes-api';
import { Cliente } from '../../../clientes/models/cliente';
import { EspaciosProyecto } from '../../../espacios/ui/espacios-proyecto/espacios-proyecto';
import { ProyectosApi } from '../../data/proyectos-api';
import { NOMBRE_FASE, Proyecto } from '../../models/proyecto';

@Component({
  selector: 'app-ficha-proyecto',
  imports: [RouterLink, MatButtonModule, EspaciosProyecto, CurrencyPipe, DatePipe],
  templateUrl: './ficha-proyecto.html',
  styleUrl: './ficha-proyecto.css',
})
export class FichaProyecto implements OnInit {
  private readonly api = inject(ProyectosApi);
  protected readonly auth = inject(AuthService);
  private readonly ruta = inject(ActivatedRoute);
  private readonly clientesApi = inject(ClientesApi);

  protected readonly proyecto = signal<Proyecto | null>(null); // null = cargando
  protected readonly error = signal<string | null>(null);
  protected readonly cliente = signal<Cliente | null>(null); // para el teléfono y el email
  protected readonly nombreFase = NOMBRE_FASE;

  ngOnInit(): void {
    // /proyectos/7 → 7
    const id = Number(this.ruta.snapshot.paramMap.get('id'));

    this.api.buscarPorId(id).subscribe({
      next: (proyecto) => {
        this.proyecto.set(proyecto);
        this.cargarCliente(proyecto.clienteId);
      },
      error: (err: HttpErrorResponse) =>
        this.error.set(
          err.status === 404 || err.status === 400
            ? 'Este proyecto no existe'
            : 'No se ha podido cargar el proyecto, inténtalo más tarde',
        ),
    });
  }

  // el proyecto solo trae el nombre del cliente: el resto se pide a cliente-service.
  // Si falla, la ficha se ve igual, solo sin teléfono ni email
  private cargarCliente(id: number): void {
    this.clientesApi.buscarPorId(id).subscribe({
      next: (cliente) => this.cliente.set(cliente),
      error: () => this.cliente.set(null), // sin él la ficha sigue sirviendo
    });
  }
}
