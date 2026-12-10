package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

// cuerpo de POST /api/auth/refresh y /api/auth/logout → { "refreshToken": "..." }
public record RefreshRequest(@NotBlank(message = "El refreshToken es obligatorio") String refreshToken) {
}
