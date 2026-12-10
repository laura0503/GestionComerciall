package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// cuerpo de PATCH /api/usuarios/yo/password → { "actual": "...", "nueva": "..." }
public record CambioPasswordRequest(
        @NotBlank(message = "La contraseña actual es obligatoria") String actual,
        @NotBlank(message = "La contraseña nueva es obligatoria")
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres") String nueva) {
}
