package com.gestioncomercial.cita.infrastructure.messaging;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.cita.application.port.out.ClienteConsultaPort;
import com.gestioncomercial.cita.infrastructure.messaging.ClienteEvento;
import com.gestioncomercial.cita.infrastructure.messaging.ClienteEventoListener;

// la copia local de clientes de cita-service: el listener la actualiza con los eventos
// y ClienteConsultaPort (el adaptador de la copia) responde "¿existe el cliente?" a partir de ella.
// PostgreSQL de Testcontainers con la migración V2; se llama a recibir(...) directamente, sin Kafka
@SpringBootTest
@Transactional
class ClienteEventoListenerTest {

    @Autowired
    private ClienteEventoListener listener;

    // el adaptador REAL (ClienteConsultaCopiaAdapter): lee la tabla copia_clientes
    @Autowired
    private ClienteConsultaPort clientes;

    private ClienteEvento evento(String tipo, Long id) {
        return new ClienteEvento(tipo, id, "Acme", "600111222", "acme@email.com", "Madrid", Instant.now());
    }

    @Test
    @DisplayName("Un cliente que no ha llegado por ningún evento no existe")
    void sinEventoNoExiste() {
        assertFalse(clientes.existeCliente(700L));
    }

    @Test
    @DisplayName("Tras ClienteCreado, el cliente existe")
    void creado() {
        listener.recibir(evento("ClienteCreado", 701L));

        assertTrue(clientes.existeCliente(701L));
    }

    @Test
    @DisplayName("Tras ClienteActualizado (por ejemplo, de la republicación) también existe")
    void actualizado() {
        listener.recibir(evento("ClienteActualizado", 702L));

        assertTrue(clientes.existeCliente(702L));
    }

    @Test
    @DisplayName("Tras ClienteBorrado, el cliente deja de existir")
    void borrado() {
        listener.recibir(evento("ClienteCreado", 703L));
        listener.recibir(new ClienteEvento("ClienteBorrado", 703L, null, null, null, null, Instant.now()));

        assertFalse(clientes.existeCliente(703L));
    }
}
