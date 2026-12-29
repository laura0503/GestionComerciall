import { Directive, ElementRef, forwardRef, inject } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

// campo de dinero que se lee bien: escribes 125000 y ves "125.000"; decimales con coma ("6.000,50").
// El formulario recibe el NÚMERO (125000), no el texto: así el backend no nota nada
@Directive({
  selector: 'input[appImporte]',
  // "soy yo quien conecta este input con el formulario" (en vez del de Angular por defecto)
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => Importe), multi: true }],
  host: {
    inputmode: 'decimal', // en el móvil sale el teclado de números
    autocomplete: 'off',
    '(input)': 'alEscribir()',
    '(blur)': 'alSalir()',
  },
})
export class Importe implements ControlValueAccessor {
  private readonly input: HTMLInputElement = inject(ElementRef).nativeElement;
  private avisarCambio: (valor: number | null) => void = () => {};
  private avisarTocado: () => void = () => {};

  // formulario → pantalla: 6000.5 → "6.000,5"
  writeValue(valor: number | null): void {
    this.input.value = valor === null || valor === undefined ? '' : formatear(String(valor).replace('.', ','));
  }

  registerOnChange(fn: (valor: number | null) => void): void {
    this.avisarCambio = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.avisarTocado = fn;
  }

  setDisabledState(desactivado: boolean): void {
    this.input.disabled = desactivado;
  }

  // pantalla → formulario, en cada tecla: se ponen los puntos y se avisa con el número
  protected alEscribir(): void {
    const { value, selectionStart } = this.input;
    // cuántas cifras (y coma) hay antes del cursor, para dejarlo en el mismo sitio después
    const antesDelCursor = limpiar(value.slice(0, selectionStart ?? value.length)).length;

    const limpio = limpiar(value);
    const formateado = formatear(limpio);
    this.input.value = formateado;
    this.input.setSelectionRange(...posicion(formateado, antesDelCursor));

    this.avisarCambio(aNumero(limpio));
  }

  protected alSalir(): void {
    this.avisarTocado();
  }
}

// deja solo cifras y una coma con 2 decimales como mucho: "6.000,505 €" → "6000,50"
export function limpiar(texto: string): string {
  const [entero, ...resto] = texto.replace(/[^\d,]/g, '').split(',');
  return resto.length ? `${entero},${resto.join('').slice(0, 2)}` : entero;
}

// pone los puntos de los miles: "6000,5" → "6.000,5"
export function formatear(limpio: string): string {
  const [entero, decimales] = limpio.split(',');
  const conPuntos = entero
    .replace(/^0+(?=\d)/, '') // sin ceros delante: "007" → "7"
    .replace(/\B(?=(\d{3})+(?!\d))/g, '.'); // un punto cada 3 cifras, empezando por la derecha
  return decimales === undefined ? conPuntos : `${conPuntos || '0'},${decimales}`;
}

// "6000,5" → 6000.5 ; vacío → null (y el campo dirá que es obligatorio)
export function aNumero(limpio: string): number | null {
  return limpio === '' || limpio === ',' ? null : Number(limpio.replace(',', '.'));
}

// dónde va el cursor: después de la misma cantidad de cifras que tenía antes (los puntos no cuentan)
function posicion(formateado: string, cifras: number): [number, number] {
  let pos = 0;
  for (let vistas = 0; pos < formateado.length && vistas < cifras; pos++) {
    if (formateado[pos] !== '.') vistas++;
  }
  return [pos, pos];
}
