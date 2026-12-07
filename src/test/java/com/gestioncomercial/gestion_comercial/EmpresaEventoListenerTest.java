package com.gestioncomercial.gestion_comercial;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.messaging.EmpresaEvento;
import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.messaging.EmpresaEventoListener;
import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.persistence.CopiaEmpresaJpaRepository;

// la copia local de empresas: el listener recibe eventos y actualiza la tabla copia_empresas
// (creada por la migración V2) en el PostgreSQL de Testcontainers.
// Se llama a recibir(...) directamente: así se prueba QUÉ hace con cada evento, sin depender de Kafka
@SpringBootTest
@Transactional
class EmpresaEventoListenerTest {

    @Autowired
    private EmpresaEventoListener listener;

    @Autowired
    private CopiaEmpresaJpaRepository copias;

    private EmpresaEvento evento(String tipo, Long id, String nombre) {
        return new EmpresaEvento(tipo, id, nombre, "Tecnología", "Madrid", "Cliente", Instant.now());
    }

    @Test
    @DisplayName("EmpresaCreada guarda la empresa en la copia local")
    void creada() {
        listener.recibir(evento("EmpresaCreada", 500L, "Acme"));

        assertEquals("Acme", copias.findById(500L).orElseThrow().getNombre());
    }

    @Test
    @DisplayName("EmpresaActualizada cambia el nombre en la copia (sin duplicar la fila)")
    void actualizada() {
        listener.recibir(evento("EmpresaCreada", 501L, "Acme"));
        listener.recibir(evento("EmpresaActualizada", 501L, "Acme SL"));

        assertEquals("Acme SL", copias.findById(501L).orElseThrow().getNombre());
        assertEquals(1, copias.findAll().stream().filter(c -> c.getId() == 501L).count());
    }

    @Test
    @DisplayName("EmpresaBorrada quita la empresa de la copia")
    void borrada() {
        listener.recibir(evento("EmpresaCreada", 502L, "Acme"));
        listener.recibir(new EmpresaEvento("EmpresaBorrada", 502L, null, null, null, null, Instant.now()));

        assertTrue(copias.findById(502L).isEmpty());
    }

    @Test
    @DisplayName("Recibir dos veces el mismo evento no rompe nada (idempotente)")
    void eventoRepetido() {
        listener.recibir(evento("EmpresaCreada", 503L, "Acme"));
        listener.recibir(evento("EmpresaCreada", 503L, "Acme"));

        assertEquals("Acme", copias.findById(503L).orElseThrow().getNombre());
    }

    @Test
    @DisplayName("Borrar una empresa que no está en la copia no da error")
    void borrarInexistente() {
        listener.recibir(new EmpresaEvento("EmpresaBorrada", 999L, null, null, null, null, Instant.now()));

        assertTrue(copias.findById(999L).isEmpty());
    }
}
