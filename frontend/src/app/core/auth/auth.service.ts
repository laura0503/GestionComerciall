import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, finalize, shareReplay, tap } from 'rxjs';

import { LoginRequest, Sesion } from './auth.models';
const CLAVE = 'sesion';

@Injectable({ providedIn: 'root' })
export class AuthService {
    private readonly http = inject(HttpClient);

    // null = sin sesión; al recargar la página se recupera de localStorage
    private readonly sesion = signal<Sesion | null>(this.leerGuardada());

    // renovación en marcha, si la hay
    private renovacion: Observable<Sesion> | null = null;

    // se recalculan solos cuando cambia la sesión
    readonly logueado = computed(() => this.sesion() !== null);
    readonly email = computed(() => this.sesion()?.email ?? null);
    readonly rol = computed(() => this.sesion()?.rol ?? null);
    // Montaje solo mira: sin botones de crear ni editar (el backend le daría 403)
    readonly puedeEditar = computed(() => this.rol() === 'ADMIN' || this.rol() === 'DISENADOR');

    login(datos: LoginRequest): Observable<Sesion> {
        // devuelve la petición sin lanzar: la lanza la pantalla de login
        return this.http.post<Sesion>('/api/auth/login', datos).pipe(
            // tap: guarda la sesión y deja pasar la respuesta igual
            tap(sesion => this.guardar(sesion))
        );
    }
    logout(): void {
        const refreshToken = this.sesion()?.refreshToken;
        if (refreshToken) {
            // invalida el refreshToken en el backend; si falla da igual, la sesión se borra igual
            this.http.post('/api/auth/logout', { refreshToken }).subscribe({ error: () => { } });
        }
        this.sesion.set(null);
        localStorage.removeItem(CLAVE);
    }

    renovar(): Observable<Sesion> {
        // el refreshToken vale una sola vez: si ya se está renovando, se comparte
        this.renovacion ??= this.http
            .post<Sesion>('/api/auth/refresh', { refreshToken: this.sesion()?.refreshToken })
            .pipe(
                tap(sesion => this.guardar(sesion)),
                finalize(() => (this.renovacion = null)),
                shareReplay(1)
            );
        return this.renovacion;
    }

    token(): string | null {
        return this.sesion()?.token ?? null;
    }

    private guardar(sesion: Sesion): void {
        this.sesion.set(sesion);
        localStorage.setItem(CLAVE, JSON.stringify(sesion));
    }

    private leerGuardada(): Sesion | null {
        // sin nada guardado → null
        const texto = localStorage.getItem(CLAVE);
        return texto ? JSON.parse(texto) : null;
    }
}