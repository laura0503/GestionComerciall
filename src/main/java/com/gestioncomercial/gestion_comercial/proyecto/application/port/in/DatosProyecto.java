package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

// los datos que llegan para crear o actualizar un proyecto (sin id)
public record DatosProyecto(String titulo, BigDecimal presupuesto, Fase fase, LocalDate fechaEntrega,
        Long clienteId, Long contactoId) {
}
