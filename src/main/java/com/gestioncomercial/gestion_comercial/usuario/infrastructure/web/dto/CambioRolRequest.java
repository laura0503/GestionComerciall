package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;

// cuerpo de PATCH /api/usuarios/{id}/rol → { "rol": "ADMIN" }
public record CambioRolRequest(Rol rol) {
}
