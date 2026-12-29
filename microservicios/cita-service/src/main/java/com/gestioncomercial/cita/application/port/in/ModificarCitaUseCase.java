package com.gestioncomercial.cita.application.port.in;

import java.time.LocalDateTime;

import com.gestioncomercial.cita.domain.model.Cita;
import com.gestioncomercial.cita.domain.model.TipoCita;

// caso de uso: cambiar los datos de una cita (si está hecha o no, no se toca aquí)
public interface ModificarCitaUseCase {
    Cita modificar(Long id, TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha, Long clienteId,
            String responsable);
}
