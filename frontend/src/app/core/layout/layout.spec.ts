import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Layout } from './layout';

describe('Layout', () => {
  let component: Layout;
  let fixture: ComponentFixture<Layout>; // es el contenedor del componente, permite acceder al HTML y al componente

  beforeEach(async () => { // se ejcuta antes de cada test
   await TestBed.configureTestingModule({
  imports: [Layout],
  providers: [provideRouter([])],   // el menú usa routerLink
}).compileComponents();

    fixture = TestBed.createComponent(Layout); // crea el componente y lo mete en el contenedor
    component = fixture.componentInstance;
    await fixture.whenStable(); // espera a que se resuelvan todas las promesas y observables
  });

  it('should create', () => { // es el test
    expect(component).toBeTruthy(); // El componente se ha creado correctamente
  });
});
