package com.gestioncomercial.actividad.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

import com.gestioncomercial.actividad.domain.model.TipoActividad;

// lo que envía el cliente (sin id ni completada: eso lo decide el servidor)
public record ActividadRequest(
        @NotNull(message = "El tipo de la actividad es obligatorio") TipoActividad tipo,
        @NotBlank(message = "El asunto de la actividad es obligatorio") @Size(max = 255) String asunto,
        @Size(max = 255) String descripcion,
        @NotNull(message = "La fecha de la actividad es obligatoria") LocalDateTime fecha,
        @NotNull(message = "La empresa de la actividad es obligatoria") Long empresaId) {
}
