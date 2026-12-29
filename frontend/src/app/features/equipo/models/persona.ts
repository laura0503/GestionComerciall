import { Rol } from '../../../core/auth/auth.models';

// una persona del estudio, tal como la devuelve /api/usuarios
export interface Persona {
  id: number;
  email: string;
  rol: Rol;
  activo: boolean; // false = no puede entrar
}

// lo que se envía al darla de alta
export interface DatosPersona {
  email: string;
  password: string;
  rol: Rol;
}
