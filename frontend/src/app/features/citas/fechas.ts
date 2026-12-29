import { formatDate } from '@angular/common';

// Date → "2027-01-05", como lo pide el backend
export function clave(dia: Date): string {
  return formatDate(dia, 'yyyy-MM-dd', 'en-US');
}

export function sumarDias(dia: Date, dias: number): Date {
  return new Date(dia.getFullYear(), dia.getMonth(), dia.getDate() + dias);
}

// el lunes de esa semana. getDay() empieza en domingo (0): con +6 y % 7, el lunes pasa a ser 0
export function lunesDe(dia: Date): Date {
  return sumarDias(dia, -((dia.getDay() + 6) % 7));
}

// los 7 días de la semana de esa fecha, de lunes a domingo
export function semanaDe(dia: Date): Date[] {
  const lunes = lunesDe(dia);
  return Array.from({ length: 7 }, (_, i) => sumarDias(lunes, i));
}

// las semanas enteras que tocan ese mes (la primera y la última pueden traer días de otro mes)
export function mesDe(dia: Date): Date[][] {
  const ultimo = new Date(dia.getFullYear(), dia.getMonth() + 1, 0); // día 0 = el último del mes anterior
  const semanas: Date[][] = [];
  let lunes = lunesDe(new Date(dia.getFullYear(), dia.getMonth(), 1));
  while (lunes <= ultimo) {
    semanas.push(semanaDe(lunes));
    lunes = sumarDias(lunes, 7);
  }
  return semanas;
}
