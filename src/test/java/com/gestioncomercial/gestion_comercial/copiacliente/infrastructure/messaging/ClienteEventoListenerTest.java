package com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.messaging.ClienteEvento;
import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.messaging.ClienteEventoListener;
import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteJpaRepository;

// la copia local de clientes: el listener recibe eventos y actualiza la tabla copia_clientes
// (creada por la migración V2) en el PostgreSQL de Testcontainers.
// Se llama a recibir(...) directamente: así se prueba QUÉ hace con cada evento, sin depender de Kafka
@SpringBootTest
@Transactional
class ClienteEventoListenerTest {

    @Autowired
    private ClienteEventoListener listener;

    @Autowired
    private CopiaClienteJpaRepository copias;

    private ClienteEvento evento(String tipo, Long id, String nombre) {
        return new ClienteEvento(tipo, id, nombre, "600111222", "acme@email.com", "Madrid", Instant.now());
    }

    @Test
    @DisplayName("ClienteCreado guarda el cliente en la copia local")
    void creado() {
        listener.recibir(evento("ClienteCreado", 500L, "Acme"));

        assertEquals("Acme", copias.findById(500L).orElseThrow().getNombre());
    }

    @Test
    @DisplayName("ClienteActualizado cambia el nombre en la copia (sin duplicar la fila)")
    void actualizado() {
        listener.recibir(evento("ClienteCreado", 501L, "Acme"));
        listener.recibir(evento("ClienteActualizado", 501L, "Acme SL"));

        assertEquals("Acme SL", copias.findById(501L).orElseThrow().getNombre());
        assertEquals(1, copias.findAll().stream().filter(c -> c.getId() == 501L).count());
    }

    @Test
    @DisplayName("ClienteBorrado quita el cliente de la copia")
    void borrado() {
        listener.recibir(evento("ClienteCreado", 502L, "Acme"));
        listener.recibir(new ClienteEvento("ClienteBorrado", 502L, null, null, null, null, Instant.now()));

        assertTrue(copias.findById(502L).isEmpty());
    }

    @Test
    @DisplayName("Recibir dos veces el mismo evento no rompe nada (idempotente)")
    void eventoRepetido() {
        listener.recibir(evento("ClienteCreado", 503L, "Acme"));
        listener.recibir(evento("ClienteCreado", 503L, "Acme"));

        assertEquals("Acme", copias.findById(503L).orElseThrow().getNombre());
    }

    @Test
    @DisplayName("Borrar un cliente que no está en la copia no da error")
    void borrarInexistente() {
        listener.recibir(new ClienteEvento("ClienteBorrado", 999L, null, null, null, null, Instant.now()));

        assertTrue(copias.findById(999L).isEmpty());
    }
}
