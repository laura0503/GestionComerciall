import { Rol } from '../../../core/auth/auth.models';

// una persona del estudio, tal como la devuelve /api/usuarios
export interface Persona {
  id: number;
  email: string;
  rol: Rol;
  activo: boolean; // false = no puede entrar
}

// lo justo para asignarle una cita (/api/usuarios/equipo)
export type PersonaEquipo = Pick<Persona, 'email' | 'rol'>;

// aún no guardamos nombres: "laura@email.com" → "laura"
export function nombreCorto(email: string): string {
  return email.split('@')[0];
}

// lo que se envía al darla de alta
export interface DatosPersona {
  email: string;
  password: string;
  rol: Rol;
}
