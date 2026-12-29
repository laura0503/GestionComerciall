import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Habitacion } from '../../../../shared/habitacion/habitacion';
import { Proyecto } from '../../models/proyecto';
import { paletaDe } from '../../../../shared/habitacion/paleta';

@Component({
  selector: 'app-tarjeta-proyecto',
  imports: [RouterLink, Habitacion, CurrencyPipe, DatePipe],
  templateUrl: './tarjeta-proyecto.html',
  styleUrl: './tarjeta-proyecto.css',
})
export class TarjetaProyecto {
  readonly proyecto = input.required<Proyecto>();// input.required = obligatorio, si no se pasa el proyecto da error

  // el mismo proyecto sale siempre con los mismos colores (el papel del pósit, sobre todo)
  protected readonly paleta = computed(() => paletaDe(this.proyecto().id));

  // el dibujo: el de su primer espacio; sin espacios, un salón con los colores de ejemplo
  protected readonly dibujo = computed(() => this.proyecto().espacio ?? { ...this.paleta(), tipo: 'SALON' });
}