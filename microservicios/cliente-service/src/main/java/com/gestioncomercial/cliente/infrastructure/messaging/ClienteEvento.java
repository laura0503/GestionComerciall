package com.gestioncomercial.cliente.infrastructure.messaging;

import java.time.Instant;

import com.gestioncomercial.cliente.domain.model.Cliente;

// el JSON que viaja por Kafka en el topic "clientes". Es el "contrato" con los otros
// servicios: si se cambia un campo, los que escuchan tienen que enterarse
public record ClienteEvento(
        String tipo, // ClienteCreado, ClienteActualizado o ClienteBorrado
        Long clienteId,
        String nombre, // null en ClienteBorrado
        String telefono,
        String email,
        String provincia,
        Instant fecha) { // cuándo pasó

    public static ClienteEvento de(String tipo, Cliente cliente) {
        return new ClienteEvento(tipo, cliente.getId(), cliente.getNombre(), cliente.getTelefono(),
                cliente.getEmail(), cliente.getProvincia(), Instant.now());
    }

    public static ClienteEvento borrado(Long clienteId) {
        return new ClienteEvento("ClienteBorrado", clienteId, null, null, null, null, Instant.now());
    }
}