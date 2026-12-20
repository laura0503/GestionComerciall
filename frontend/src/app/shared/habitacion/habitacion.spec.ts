import { TestBed } from '@angular/core/testing';

import { Habitacion } from './habitacion';

describe('Habitacion', () => {
  it('pinta la pared del color que recibe', async () => {
    const fixture = TestBed.createComponent(Habitacion);
    fixture.componentRef.setInput('pared', '#123456');
    await fixture.whenStable();

    const pared = fixture.nativeElement.querySelector('rect');
    expect(pared.getAttribute('fill')).toBe('#123456');
  });
});
