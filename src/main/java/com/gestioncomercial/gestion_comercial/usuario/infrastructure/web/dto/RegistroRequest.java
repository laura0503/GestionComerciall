package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;

// lo que envía el cliente para darse de alta
public record RegistroRequest(
        @NotBlank(message = "El email es obligatorio") @Email(message = "El email no es válido") String email,
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres") String password,
        Rol rol) {
}
