import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { Importe, aNumero, formatear, limpiar } from './importe';

// un formulario mínimo para probar la directiva como la usaría una pantalla
@Component({
  imports: [ReactiveFormsModule, Importe],
  template: '<input appImporte [formControl]="presupuesto" />',
})
class ConImporte {
  presupuesto = new FormControl<number | null>(null);
}

describe('Importe', () => {
  it('pone los puntos de los miles y quita lo que no son cifras', () => {
    expect(formatear(limpiar('125000'))).toBe('125.000');
    expect(formatear(limpiar('6.000,505 €'))).toBe('6.000,50');
    expect(formatear(limpiar('0007'))).toBe('7');
    expect(formatear(limpiar(',5'))).toBe('0,5');
  });

  it('convierte el texto en el número que va al backend', () => {
    expect(aNumero(limpiar('6.000,5'))).toBe(6000.5);
    expect(aNumero(limpiar('125.000'))).toBe(125000);
    expect(aNumero('')).toBeNull();
  });

  it('al escribir se ven los puntos y el formulario recibe el número', () => {
    const fixture = TestBed.createComponent(ConImporte);
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');

    input.value = '1250000';
    input.dispatchEvent(new Event('input'));

    expect(input.value).toBe('1.250.000');
    expect(fixture.componentInstance.presupuesto.value).toBe(1250000);
  });

  it('al editar, el número que ya había sale con sus puntos', () => {
    const fixture = TestBed.createComponent(ConImporte);
    fixture.componentInstance.presupuesto.setValue(6500.5);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('input').value).toBe('6.500,5');
  });
});
