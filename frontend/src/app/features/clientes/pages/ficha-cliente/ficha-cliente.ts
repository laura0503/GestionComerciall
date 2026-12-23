import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ContactosApi } from '../../../contactos/data/contactos-api';
import { ProyectosApi } from '../../../proyectos/data/proyectos-api';
import { Proyecto } from '../../../proyectos/models/proyecto';
import { TarjetaProyecto } from '../../../proyectos/ui/tarjeta-proyecto/tarjeta-proyecto';
import { Contacto } from '../../../contactos/models/contacto';
import { ClientesApi } from '../../data/clientes-api';
import { Cliente } from '../../models/cliente';

@Component({
  selector: 'app-ficha-cliente',
  imports: [RouterLink, TarjetaProyecto],
  templateUrl: './ficha-cliente.html',
  styleUrl: './ficha-cliente.css',
})
export class FichaCliente implements OnInit {
  private readonly api = inject(ClientesApi);
  private readonly ruta = inject(ActivatedRoute); // la URL en la que estamos
  private readonly contactosApi = inject(ContactosApi);
  private readonly proyectosApi = inject(ProyectosApi);

  protected readonly cliente = signal<Cliente | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly contactos = signal<Contacto[] | null>(null); // null = cargando
  protected readonly errorContactos = signal(false);
  protected readonly proyectos = signal<Proyecto[] | null>(null); // null = cargando
  protected readonly errorProyectos = signal(false);

  ngOnInit(): void {
    // /clientes/7 → 7, como un @PathVariable
    const id = Number(this.ruta.snapshot.paramMap.get('id'));

    this.api.buscarPorId(id).subscribe({
      next: (cliente) => this.cliente.set(cliente),
      error: (err: HttpErrorResponse) =>
        this.error.set(
          err.status === 404 || err.status === 400
            ? 'Este cliente no existe'
            : 'No se ha podido cargar el cliente, inténtalo más tarde',
        ),
    });
    
    // a la vez que el cliente, sin esperarlo
    this.contactosApi.listarPorCliente(id).subscribe({
      next: (contactos) => this.contactos.set(contactos),
      error: () => this.errorContactos.set(true),
    });

    this.proyectosApi.listarPorCliente(id).subscribe({
      next: (proyectos) => this.proyectos.set(proyectos),
      error: () => this.errorProyectos.set(true),
    });
  }
}