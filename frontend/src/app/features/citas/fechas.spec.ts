import { clave, mesDe, semanaDe } from './fechas';

describe('fechas de la agenda', () => {
  it('la semana va de lunes a domingo, también si el día es domingo', () => {
    const semana = semanaDe(new Date(2027, 0, 10)).map(clave); // domingo 10 de enero
    expect(semana[0]).toBe('2027-01-04');
    expect(semana[6]).toBe('2027-01-10');
  });

  it('el mes trae semanas enteras, con los días sueltos de los meses de al lado', () => {
    const enero = mesDe(new Date(2027, 0, 15));
    expect(clave(enero[0][0])).toBe('2026-12-28');
    expect(clave(enero.at(-1)![6])).toBe('2027-01-31');
    expect(mesDe(new Date(2027, 1, 1)).length).toBe(4); // febrero de 2027 empieza en lunes: 4 semanas justas
  });
});
