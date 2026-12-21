package com.gestioncomercial.cita.application.port.in;

import com.gestioncomercial.cita.domain.model.Cita;

public interface CompletarCitaUseCase {

    // "dime qué cita (id) y te la devuelvo marcada como completada"
    Cita completar(Long id);
}
