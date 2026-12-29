export type Rol = 'ADMIN' | 'DISENADOR' | 'MONTADOR'; // los mismos que el enum Rol del backend

// cómo se lee cada rol en la pantalla
export const NOMBRE_ROL: Record<Rol, string> = {
    ADMIN: 'Dirección',
    DISENADOR: 'Diseño',
    MONTADOR: 'Montaje',
};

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