import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { Login } from './core/auth/login/login';
import { Inicio } from './features/inicio/inicio';
import { Layout } from './core/layout/layout';
import { ListaClientes } from './features/clientes/pages/lista-clientes/lista-clientes';
import { NuevoCliente } from './features/clientes/pages/nuevo-cliente/nuevo-cliente';
import { FichaCliente } from './features/clientes/pages/ficha-cliente/ficha-cliente';
export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: '',
    component: Layout,
    canActivate: [authGuard],
    children: [
      { path: 'inicio', component: Inicio },
      { path: '', redirectTo: 'inicio', pathMatch: 'full' },
      { path: 'clientes', component: ListaClientes },
      { path: 'clientes/nuevo', component: NuevoCliente },
            { path: 'clientes/:id', component: FichaCliente }, // después de 'nuevo'
    ],
  },
  { path: '**', redirectTo: 'inicio' },
];