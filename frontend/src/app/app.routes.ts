import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { Login } from './core/auth/login/login';
import { Inicio } from './features/inicio/inicio';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'inicio', component: Inicio, canActivate: [authGuard] },
  { path: '', redirectTo: 'inicio', pathMatch: 'full' },
  { path: '**', redirectTo: 'inicio' }

];