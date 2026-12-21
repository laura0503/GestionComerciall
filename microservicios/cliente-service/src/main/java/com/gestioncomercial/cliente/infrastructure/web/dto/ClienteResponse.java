package com.gestioncomercial.cliente.infrastructure.web.dto;

import com.gestioncomercial.cliente.domain.model.Cliente;

// datos que devuelve la API
public record ClienteResponse(Long id, String nombre, String telefono, String email, String provincia) {

    // dominio → DTO
    public static ClienteResponse desde(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTelefono(),
                cliente.getEmail(),
                cliente.getProvincia());
    }
}
