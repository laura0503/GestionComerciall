package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ClienteDeContactoPort;
import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteEntity;
import com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence.CopiaClienteJpaRepository;

// responde "¿cómo se llama el cliente X?" mirando la COPIA LOCAL (tabla copia_clientes),
// que mantienen al día los eventos de Kafka. Ya NO pregunta a cliente-service por HTTP:
// si cliente-service está caído, los contactos siguen funcionando
@Component
public class ClienteDeContactoCopiaAdapter implements ClienteDeContactoPort {

    private final CopiaClienteJpaRepository copias;

    public ClienteDeContactoCopiaAdapter(CopiaClienteJpaRepository copias) {
        this.copias = copias;
    }

    @Override
    public Optional<String> buscarNombre(Long clienteId) {
        // no está en la copia → Optional vacío → el servicio responde 404 (igual que
        // antes)
        return copias.findById(clienteId).map(CopiaClienteEntity::getNombre);
    }
}