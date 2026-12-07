package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

// cuerpo de PATCH /api/usuarios/yo/password → { "actual": "...", "nueva": "..." }
public record CambioPasswordRequest(String actual, String nueva) {
}
