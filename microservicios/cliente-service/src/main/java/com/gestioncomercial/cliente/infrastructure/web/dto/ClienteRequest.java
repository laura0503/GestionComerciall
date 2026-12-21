package com.gestioncomercial.cliente.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.gestioncomercial.cliente.application.port.in.DatosCliente;

// datos que envía el cliente para crear o actualizar un cliente (sin id)
public record ClienteRequest(
        @NotBlank(message = "El nombre del cliente es obligatorio") @Size(max = 255) String nombre,
        @NotBlank(message = "El sector del cliente es obligatorio") @Size(max = 255) String sector,
        @NotBlank(message = "La provincia del cliente es obligatoria") @Size(max = 255) String provincia,
        @NotBlank(message = "El estado del cliente es obligatorio") @Size(max = 255) String estado) {

    // JSON → datos que entiende el caso de uso
    public DatosCliente aDatos() {
        return new DatosCliente(nombre, sector, provincia, estado);
    }
}
