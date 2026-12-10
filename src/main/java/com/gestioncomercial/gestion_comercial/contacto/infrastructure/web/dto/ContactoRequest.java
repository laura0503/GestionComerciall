package com.gestioncomercial.gestion_comercial.contacto.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;

import com.gestioncomercial.gestion_comercial.contacto.application.port.in.DatosContacto;

// datos que envía el cliente para crear o actualizar un contacto (sin id)
public record ContactoRequest(
        @NotBlank(message = "El nombre del contacto es obligatorio") @Size(max = 255) String nombre,
        @Size(max = 255) String apellidos,
        @Size(max = 255) String cargo,
        @Email(message = "El email del contacto no es válido") @Size(max = 255) String email,
        @Size(max = 255) String telefono,
        @NotNull(message = "La empresa del contacto es obligatoria") Long empresaId) {

    // JSON → datos que entiende el caso de uso
    public DatosContacto aDatos() {
        return new DatosContacto(nombre, apellidos, cargo, email, telefono, empresaId);
    }
}
