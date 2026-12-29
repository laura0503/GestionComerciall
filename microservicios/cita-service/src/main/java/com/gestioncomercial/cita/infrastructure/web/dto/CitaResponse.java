package com.gestioncomercial.cita.infrastructure.web.dto;

import java.time.LocalDateTime;

import com.gestioncomercial.cita.domain.model.Cita;
import com.gestioncomercial.cita.domain.model.TipoCita;

// lo que devolvemos al cliente
public record CitaResponse(
        Long id,
        TipoCita tipo,
        String asunto,
        String descripcion,
        LocalDateTime fecha,
        boolean completada,
        Long clienteId,
        String responsable) {

    // dominio → DTO
    public static CitaResponse desde(Cita cita) {
        return new CitaResponse(
                cita.getId(),
                cita.getTipo(),
                cita.getAsunto(),
                cita.getDescripcion(),
                cita.getFecha(),
                cita.isCompletada(),
                cita.getClienteId(),
                cita.getResponsable());
    }
}
