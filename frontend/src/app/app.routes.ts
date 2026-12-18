import { Routes } from '@angular/router';

import { Login } from './core/auth/login/login';
import { Inicio } from './features/inicio/inicio';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'inicio', component: Inicio },
  { path: '', redirectTo: 'inicio', pathMatch: 'full' },
  { path: '**', redirectTo: 'inicio' }
];