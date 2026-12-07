package com.gestioncomercial.actividad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.actividad.application.port.out.EmpresaConsultaPort;
import com.gestioncomercial.actividad.infrastructure.messaging.EmpresaEvento;
import com.gestioncomercial.actividad.infrastructure.messaging.EmpresaEventoListener;

// la copia local de empresas de actividad-service: el listener la actualiza con los eventos
// y EmpresaConsultaPort (el adaptador de la copia) responde "¿existe la empresa?" a partir de ella.
// PostgreSQL de Testcontainers con la migración V2; se llama a recibir(...) directamente, sin Kafka
@SpringBootTest
@Transactional
class EmpresaEventoListenerTest {

    @Autowired
    private EmpresaEventoListener listener;

    // el adaptador REAL (EmpresaConsultaCopiaAdapter): lee la tabla copia_empresas
    @Autowired
    private EmpresaConsultaPort empresas;

    private EmpresaEvento evento(String tipo, Long id) {
        return new EmpresaEvento(tipo, id, "Acme", "Tecnología", "Madrid", "Cliente", Instant.now());
    }

    @Test
    @DisplayName("Una empresa que no ha llegado por ningún evento no existe")
    void sinEventoNoExiste() {
        assertFalse(empresas.existeEmpresa(700L));
    }

    @Test
    @DisplayName("Tras EmpresaCreada, la empresa existe")
    void creada() {
        listener.recibir(evento("EmpresaCreada", 701L));

        assertTrue(empresas.existeEmpresa(701L));
    }

    @Test
    @DisplayName("Tras EmpresaActualizada (por ejemplo, de la republicación) también existe")
    void actualizada() {
        listener.recibir(evento("EmpresaActualizada", 702L));

        assertTrue(empresas.existeEmpresa(702L));
    }

    @Test
    @DisplayName("Tras EmpresaBorrada, la empresa deja de existir")
    void borrada() {
        listener.recibir(evento("EmpresaCreada", 703L));
        listener.recibir(new EmpresaEvento("EmpresaBorrada", 703L, null, null, null, null, Instant.now()));

        assertFalse(empresas.existeEmpresa(703L));
    }
}
