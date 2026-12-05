package com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.messaging;

import java.time.Instant;

// el JSON que publica empresa-service en el topic "empresas".
// Es una COPIA del contrato (los microservicios no comparten clases): mismos campos, mismos nombres
public record EmpresaEvento(
        String tipo,
        Long empresaId,
        String nombre,
        String sector,
        String provincia,
        String estado,
        Instant fecha) {
}