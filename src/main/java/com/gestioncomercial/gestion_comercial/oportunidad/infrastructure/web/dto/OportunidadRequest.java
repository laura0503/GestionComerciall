package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.DatosOportunidad;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Fase;

// datos que envía el cliente para crear o actualizar una oportunidad (sin id)
public record OportunidadRequest(
        @NotBlank(message = "El título de la oportunidad es obligatorio") @Size(max = 255) String titulo,
        @NotNull(message = "El importe de la oportunidad es obligatorio")
        @PositiveOrZero(message = "El importe no puede ser negativo") BigDecimal importe,
        Fase fase,
        LocalDate fechaCierrePrevista,
        @NotNull(message = "La empresa de la oportunidad es obligatoria") Long empresaId,
        Long contactoId) {

    // JSON → datos que entiende el caso de uso
    public DatosOportunidad aDatos() {
        return new DatosOportunidad(titulo, importe, fase, fechaCierrePrevista, empresaId, contactoId);
    }
}
