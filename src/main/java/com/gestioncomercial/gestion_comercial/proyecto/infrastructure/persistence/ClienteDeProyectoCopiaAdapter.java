package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteEntity;
import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ClienteDeProyectoPort;

// responde "¿cómo se llama el cliente X?" mirando la COPIA LOCAL (tabla copia_clientes),
// que mantienen al día los eventos de Kafka. Ya NO pregunta a cliente-service por HTTP:
// si cliente-service está caído, los proyectos siguen funcionando
@Component
public class ClienteDeProyectoCopiaAdapter implements ClienteDeProyectoPort {

    private final CopiaClienteJpaRepository copias;

    public ClienteDeProyectoCopiaAdapter(CopiaClienteJpaRepository copias) {
        this.copias = copias;
    }

    @Override
    public Optional<String> buscarNombre(Long clienteId) {
        // no está en la copia → Optional vacío → el servicio responde 404 (igual que
        // antes)
        return copias.findById(clienteId).map(CopiaClienteEntity::getNombre);
    }
}
