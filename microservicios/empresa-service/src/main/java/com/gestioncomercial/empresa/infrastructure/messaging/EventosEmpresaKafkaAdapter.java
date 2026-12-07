
package com.gestioncomercial.empresa.infrastructure.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.gestioncomercial.empresa.application.port.out.EventosEmpresaPort;
import com.gestioncomercial.empresa.domain.model.Empresa;

// quien CUMPLE el puerto EventosEmpresaPort usando Kafka (adaptador de salida)
@Component
public class EventosEmpresaKafkaAdapter implements EventosEmpresaPort {

    public static final String TOPIC = "empresas";

    private final KafkaTemplate<String, EmpresaEvento> kafka;

    public EventosEmpresaKafkaAdapter(KafkaTemplate<String, EmpresaEvento> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void empresaCreada(Empresa empresa) {
        publicar(EmpresaEvento.de("EmpresaCreada", empresa));
    }

    @Override
    public void empresaActualizada(Empresa empresa) {
        publicar(EmpresaEvento.de("EmpresaActualizada", empresa));
    }

    @Override
    public void empresaBorrada(Long empresaId) {
        publicar(EmpresaEvento.borrada(empresaId));
    }

    // la CLAVE del mensaje es el id de la empresa: Kafka garantiza que los eventos
    // con la
    // misma clave llegan EN ORDEN (nunca "Borrada" antes que "Creada" para la misma
    // empresa)
    private void publicar(EmpresaEvento evento) {
        kafka.send(TOPIC, String.valueOf(evento.empresaId()), evento);
    }
}
