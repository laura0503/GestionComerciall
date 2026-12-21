
package com.gestioncomercial.cliente.infrastructure.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.gestioncomercial.cliente.domain.model.Cliente;

// quien CUMPLE el puerto EventosClientePort usando Kafka (adaptador de salida)
@Component
public class EventosClienteKafkaAdapter implements EventosClientePort {

    public static final String TOPIC = "clientes";

    private final KafkaTemplate<String, ClienteEvento> kafka;

    public EventosClienteKafkaAdapter(KafkaTemplate<String, ClienteEvento> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void clienteCreado(Cliente cliente) {
        publicar(ClienteEvento.de("ClienteCreado", cliente));
    }

    @Override
    public void clienteActualizado(Cliente cliente) {
        publicar(ClienteEvento.de("ClienteActualizado", cliente));
    }

    @Override
    public void clienteBorrado(Long clienteId) {
        publicar(ClienteEvento.borrado(clienteId));
    }

    // la CLAVE del mensaje es el id del cliente: Kafka garantiza que los eventos
    // con la
    // misma clave llegan EN ORDEN (nunca "Borrada" antes que "Creada" para la misma
    // cliente)
    private void publicar(ClienteEvento evento) {
        kafka.send(TOPIC, String.valueOf(evento.clienteId()), evento);
    }
}
