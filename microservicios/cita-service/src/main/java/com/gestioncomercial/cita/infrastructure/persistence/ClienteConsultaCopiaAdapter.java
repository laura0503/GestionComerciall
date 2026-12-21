package com.gestioncomercial.cita.infrastructure.persistence;

import org.springframework.stereotype.Component;

import com.gestioncomercial.cita.application.port.out.ClienteConsultaPort;

// responde "¿existe el cliente X?" mirando la COPIA LOCAL (tabla copia_clientes),
// que mantienen al día los eventos de Kafka. Ya NO pregunta a cliente-service por HTTP:
// si cliente-service está caído, se pueden seguir registrando citas
@Component
public class ClienteConsultaCopiaAdapter implements ClienteConsultaPort {

    private final CopiaClienteJpaRepository copias;

    public ClienteConsultaCopiaAdapter(CopiaClienteJpaRepository copias) {
        this.copias = copias;
    }

    @Override
    public boolean existeCliente(Long clienteId) {
        return copias.existsById(clienteId);
    }
}
