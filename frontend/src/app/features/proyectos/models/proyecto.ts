// las mismas fases que el enum Fase del backend
export type Fase = 'IDEA' | 'DISENO' | 'COMPRAS' | 'OBRA' | 'ENTREGADO' | 'CANCELADO';

// cómo se escribe cada fase en pantalla
export const NOMBRE_FASE: Record<Fase, string> = {
  IDEA: 'Idea',
  DISENO: 'Diseño',
  COMPRAS: 'Compras',
  OBRA: 'Obra',
  ENTREGADO: 'Entregado',
  CANCELADO: 'Cancelado',
};

// el proyecto tal como lo devuelve /api/proyectos
export interface Proyecto {
  id: number;
  titulo: string;
  presupuesto: number;
  fase: Fase;
  fechaEntrega: string | null; // "2027-02-12", opcional
  clienteId: number;
  clienteNombre: string;
  contactoId: number | null; // opcional
  contactoNombre: string | null;
  espacio: EspacioPrincipal | null; // el primero que se añadió; null si aún no tiene
}

// lo que trae cada proyecto de su primer espacio, para dibujar el pósit
export interface EspacioPrincipal {
  tipo: string; // "SALON", "BANO"...
  pared: string;
  suelo: string;
  muebles: string;
  detalles: string;
}
// lo que se envía al crear un proyecto (la fase la pone el backend: IDEA)
export interface DatosProyecto {
  titulo: string;
  presupuesto: number;
  fechaEntrega: string | null;
  clienteId: number;
  contactoId?: number | null; // opcional
}
