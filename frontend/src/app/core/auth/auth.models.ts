export type Rol = 'ADMIN' | 'COMERCIAL'; //como enum 

export interface LoginRequest {
    email: string;
    password: string;
}

export interface Sesion{
    token: string;
    refreshToken: string;
    email: string;
    rol: Rol;
}