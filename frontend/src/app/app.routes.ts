import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { Login } from './core/auth/login/login';
import { Inicio } from './features/inicio/inicio';
import { Layout } from './core/layout/layout';
import { ListaClientes } from './features/clientes/pages/lista-clientes/lista-clientes';
import { NuevoCliente } from './features/clientes/pages/nuevo-cliente/nuevo-cliente';
import { FichaCliente } from './features/clientes/pages/ficha-cliente/ficha-cliente';
import { TableroProyectos } from './features/proyectos/pages/tablero-proyectos/tablero-proyectos';
import { FormularioProyecto } from './features/proyectos/pages/formulario-proyecto/formulario-proyecto';
import { FichaProyecto } from './features/proyectos/pages/ficha-proyecto/ficha-proyecto';
export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: '',
    component: Layout,
    canActivate: [authGuard],
    children: [
      { path: 'inicio', component: Inicio },
      { path: '', redirectTo: 'proyectos', pathMatch: 'full' }, // lo primero que se ve
      { path: 'proyectos', component: TableroProyectos },
      { path: 'clientes', component: ListaClientes },
      { path: 'clientes/nuevo', component: NuevoCliente },
      { path: 'clientes/:id', component: FichaCliente }, // después de 'nuevo'
      { path: 'proyectos/nuevo', component: FormularioProyecto },
      { path: 'proyectos/:id/editar', component: FormularioProyecto }, // el mismo formulario, para editar
      { path: 'proyectos/:id', component: FichaProyecto }, // después de 'nuevo'
    ],
  },
  { path: '**', redirectTo: 'proyectos' },
];