package com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.messaging;

import java.time.Instant;

// el JSON que publica cliente-service en el topic "clientes".
// Es una COPIA del contrato (los microservicios no comparten clases): mismos campos, mismos nombres
public record ClienteEvento(
        String tipo,
        Long clienteId,
        String nombre,
        String telefono,
        String email,
        String provincia,
        Instant fecha) {
}