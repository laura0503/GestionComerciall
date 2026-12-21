package com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteEntity;
import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteJpaRepository;

// adaptador de ENTRADA: escucha el topic "clientes" y mantiene la copia local al día.
// Va directo al repositorio porque solo COPIA datos: no hay reglas de negocio que aplicar
@Component
public class ClienteEventoListener {

    private static final Logger log = LoggerFactory.getLogger(ClienteEventoListener.class);

    private final CopiaClienteJpaRepository copias;

    public ClienteEventoListener(CopiaClienteJpaRepository copias) {
        this.copias = copias;
    }

    // groupId "gestion-comercial": el monolito es UN grupo. Kafka recuerda hasta
    // qué evento ha leído
    @KafkaListener(topics = "clientes", groupId = "gestion-comercial")
    public void recibir(ClienteEvento evento) {
        switch (evento.tipo()) {
            // crear y actualizar hacen lo mismo: guardar id + nombre (si ya existe, lo
            // sobrescribe)
            case "ClienteCreado", "ClienteActualizado" ->
                copias.save(new CopiaClienteEntity(evento.clienteId(), evento.nombre()));
            case "ClienteBorrado" -> copias.deleteById(evento.clienteId());
            default -> log.warn("Evento de cliente desconocido, se ignora: {}", evento.tipo());
        }
        log.info("Copia de clientes actualizada: {} {}", evento.tipo(), evento.clienteId());
    }
}