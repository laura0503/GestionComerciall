import { Component, input } from '@angular/core';

@Component({
  selector: 'app-habitacion',
  templateUrl: './habitacion.html',
  styleUrl: './habitacion.css',
})
export class Habitacion {
  // colores que recibe desde fuera; si no llegan, usa estos
  readonly pared = input('#c9cdb4');
  readonly suelo = input('#b98d62');
  readonly muebles = input('#5f6b45');
  readonly detalles = input('#d99a6c');

  // qué se dibuja: SALON, DORMITORIO, COCINA... (los tipos de espacio). Por defecto, el salón
  readonly tipo = input<string>('SALON');
}