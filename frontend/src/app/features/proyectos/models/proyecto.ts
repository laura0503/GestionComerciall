// las mismas fases que el enum Fase del backend
export type Fase = 'IDEA' | 'DISENO' | 'COMPRAS' | 'OBRA' | 'ENTREGADO' | 'CANCELADO';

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
}
// lo que se envía al crear un proyecto (la fase la pone el backend: IDEA)
export interface DatosProyecto {
  titulo: string;
  presupuesto: number;
  fechaEntrega: string | null;
  clienteId: number;
}
