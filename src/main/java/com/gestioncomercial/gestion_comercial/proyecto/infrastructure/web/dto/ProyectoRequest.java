package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.DatosProyecto;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

// datos que envía el cliente para crear o actualizar un proyecto (sin id)
public record ProyectoRequest(
        @NotBlank(message = "El título del proyecto es obligatorio") @Size(max = 255) String titulo,
        @NotNull(message = "El presupuesto del proyecto es obligatorio")
        @PositiveOrZero(message = "El presupuesto no puede ser negativo") BigDecimal presupuesto,
        Fase fase,
        LocalDate fechaEntrega,
        @NotNull(message = "El cliente del proyecto es obligatorio") Long clienteId,
        Long contactoId) {

    // JSON → datos que entiende el caso de uso
    public DatosProyecto aDatos() {
        return new DatosProyecto(titulo, presupuesto, fase, fechaEntrega, clienteId, contactoId);
    }
}
