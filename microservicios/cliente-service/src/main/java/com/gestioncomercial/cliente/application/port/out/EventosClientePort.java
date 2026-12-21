package com.gestioncomercial.cliente.application.port.out;

import com.gestioncomercial.cliente.domain.model.Cliente;

// avisar a otros servicios de lo que HA PASADO con los clientes.
// El núcleo solo dice "ha pasado esto": no sabe que detrás está Kafka
// (mañana podría ser RabbitMQ y el núcleo no cambiaría)
public interface EventosClientePort {

    void clienteCreado(Cliente cliente);

    void clienteActualizado(Cliente cliente);

    void clienteBorrado(Long clienteId);
}