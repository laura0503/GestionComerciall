package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web.dto;

import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

import jakarta.validation.constraints.NotNull;

// cuerpo del PATCH para mover un proyecto de fase: { "fase": "OBRA" }
public record CambioFaseRequest(@NotNull(message = "La fase es obligatoria") Fase fase) {
}
