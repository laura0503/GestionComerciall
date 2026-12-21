package com.gestioncomercial.cita.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

import com.gestioncomercial.cita.domain.model.TipoCita;

// lo que envía el cliente (sin id ni completada: eso lo decide el servidor)
public record CitaRequest(
        @NotNull(message = "El tipo de la cita es obligatorio") TipoCita tipo,
        @NotBlank(message = "El asunto de la cita es obligatorio") @Size(max = 255) String asunto,
        @Size(max = 255) String descripcion,
        @NotNull(message = "La fecha de la cita es obligatoria") LocalDateTime fecha,
        @NotNull(message = "La empresa de la cita es obligatoria") Long empresaId) {
}
