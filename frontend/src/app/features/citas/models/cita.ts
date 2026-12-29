export type TipoCita = 'VISITA' | 'REUNION' | 'LLAMADA' | 'ENTREGA';

// cómo se lee cada tipo en la pantalla
export const NOMBRE_TIPO_CITA: Record<TipoCita, string> = {
  VISITA: 'Visita',
  REUNION: 'Reunión',
  LLAMADA: 'Llamada',
  ENTREGA: 'Entrega',
};

// la cita tal como la devuelve /api/citas
export interface Cita {
  id: number;
  tipo: TipoCita;
  asunto: string;
  descripcion: string | null;
  fecha: string; // "2027-01-05T10:00:00"
  completada: boolean;
  clienteId: number;
  responsable: string | null; // email de quien va; null = sin asignar
}

// lo que se envía al crear y al editar: ni el id ni si está hecha, eso lo pone el backend
export type DatosCita = Omit<Cita, 'id' | 'completada'>;
