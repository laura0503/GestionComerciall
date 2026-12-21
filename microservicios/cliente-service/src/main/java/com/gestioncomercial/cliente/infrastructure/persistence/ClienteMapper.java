package com.gestioncomercial.cliente.infrastructure.persistence;

import com.gestioncomercial.cliente.domain.model.Cliente;

// traductor entre el dominio y la tabla
public class ClienteMapper {

    private ClienteMapper() {
        // solo métodos static
    }

    // dominio → tabla (para guardar)
    public static ClienteEntity aEntity(Cliente cliente) {
        return new ClienteEntity(cliente.getId(), cliente.getNombre(), cliente.getTelefono(),
                cliente.getEmail(), cliente.getProvincia());
    }

    // tabla → dominio (al leer)
    public static Cliente aDominio(ClienteEntity entity) {
        return new Cliente(entity.getId(), entity.getNombre(), entity.getTelefono(),
                entity.getEmail(), entity.getProvincia());
    }
}
