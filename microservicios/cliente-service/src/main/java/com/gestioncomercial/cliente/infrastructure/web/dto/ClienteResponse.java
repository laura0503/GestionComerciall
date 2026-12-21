package com.gestioncomercial.cliente.infrastructure.web.dto;

import com.gestioncomercial.cliente.domain.model.Cliente;

// datos que devuelve la API al cliente
public record ClienteResponse(Long id, String nombre, String sector, String provincia, String estado) {

    // dominio → DTO
    public static ClienteResponse desde(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getSector(),
                cliente.getProvincia(),
                cliente.getEstado());
    }
}
