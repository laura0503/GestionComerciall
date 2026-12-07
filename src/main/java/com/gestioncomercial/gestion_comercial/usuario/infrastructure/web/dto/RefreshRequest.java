package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

// cuerpo de POST /api/auth/refresh y /api/auth/logout → { "refreshToken": "..." }
public record RefreshRequest(String refreshToken) {
}
