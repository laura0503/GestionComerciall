package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;

// cuerpo de PATCH /api/usuarios/{id}/rol → { "rol": "ADMIN" }
public record CambioRolRequest(@NotNull(message = "El rol es obligatorio") Rol rol) {
}
