package com.gestioncomercial.cliente.infrastructure.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.gestioncomercial.cliente.application.port.in.DatosCliente;

// datos que se envían para crear o actualizar un cliente (sin id)
public record ClienteRequest(
        @NotBlank(message = "El nombre del cliente es obligatorio") @Size(max = 255) String nombre,
        @Size(max = 20, message = "El teléfono no puede tener más de 20 caracteres") String telefono,
        @Email(message = "El email no tiene un formato válido") @Size(max = 255) String email,
        @NotBlank(message = "La provincia del cliente es obligatoria") @Size(max = 255) String provincia) {

    // JSON → datos que entiende el caso de uso
    public DatosCliente aDatos() {
        return new DatosCliente(nombre, telefono, email, provincia);
    }
}
