// el contacto tal como lo devuelve /api/contactos
export interface Contacto {
  id: number;
  nombre: string;
  apellidos: string | null; // opcional
  cargo: string | null; // opcional
  email: string | null; // opcional
  telefono: string | null; // opcional
  clienteId: number;
  clienteNombre: string;
}