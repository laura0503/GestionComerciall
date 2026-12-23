// los mismos tipos que el enum TipoEspacio del backend
export type TipoEspacio =
  | 'SALON'
  | 'DORMITORIO'
  | 'COCINA'
  | 'BANO'
  | 'COMEDOR'
  | 'DESPACHO'
  | 'TERRAZA'
  | 'LOCAL'
  | 'OTRO';

// cómo se escribe cada tipo en pantalla
export const NOMBRE_TIPO: Record<TipoEspacio, string> = {
  SALON: 'Salón',
  DORMITORIO: 'Dormitorio',
  COCINA: 'Cocina',
  BANO: 'Baño',
  COMEDOR: 'Comedor',
  DESPACHO: 'Despacho',
  TERRAZA: 'Terraza',
  LOCAL: 'Local',
  OTRO: 'Otro',
};

// el espacio tal como lo devuelve /api/proyectos/{id}/espacios
export interface Espacio {
  id: number;
  proyectoId: number;
  tipo: TipoEspacio;
  nombre: string | null; // opcional: "Dormitorio de los niños"
  pared: string; // colores "#a1b2c3"
  suelo: string;
  muebles: string;
  detalles: string;
}

// lo que se envía. Colores: los 4 o ninguno (sin ellos, el backend pone unos por defecto)
export interface DatosEspacio {
  tipo: TipoEspacio;
  nombre: string | null;
  pared?: string;
  suelo?: string;
  muebles?: string;
  detalles?: string;
}
