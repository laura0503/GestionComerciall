package com.gestioncomercial.cita.application.port.in;

import java.time.LocalDateTime;

import com.gestioncomercial.cita.domain.model.Cita;
import com.gestioncomercial.cita.domain.model.TipoCita;

// caso de uso: dar de alta una cita nueva
public interface RegistrarCitaUseCase {
    Cita registrar(TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha, Long clienteId,
            String responsable);
}
