// el cliente tal como lo devuelve /api/clientes
export interface Cliente {
  id: number;
  nombre: string;
  sector: string;
  provincia: string;
  estado: string;
}

// lo que se envía al crear: igual, pero sin id
export type DatosCliente = Omit<Cliente, 'id'>;