package com.gestioncomercial.empresa.infrastructure.messaging;

import java.time.Instant;

import com.gestioncomercial.empresa.domain.model.Empresa;

// el JSON que viaja por Kafka en el topic "empresas". Es el "contrato" con los otros
// servicios: si se cambia un campo, los que escuchan tienen que enterarse
public record EmpresaEvento(
        String tipo, // EmpresaCreada, EmpresaActualizada o EmpresaBorrada
        Long empresaId,
        String nombre, // null en EmpresaBorrada
        String sector,
        String provincia,
        String estado,
        Instant fecha) { // cuándo pasó

    public static EmpresaEvento de(String tipo, Empresa empresa) {
        return new EmpresaEvento(tipo, empresa.getId(), empresa.getNombre(), empresa.getSector(),
                empresa.getProvincia(), empresa.getEstado(), Instant.now());
    }

    public static EmpresaEvento borrada(Long empresaId) {
        return new EmpresaEvento("EmpresaBorrada", empresaId, null, null, null, null, Instant.now());
    }
}