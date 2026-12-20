import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { Login } from './core/auth/login/login';
import { Inicio } from './features/inicio/inicio';
import { Layout } from './core/layout/layout';
import { ListaClientes } from './features/clientes/pages/lista-clientes/lista-clientes';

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
    ],
  },
  { path: '**', redirectTo: 'inicio' },
];