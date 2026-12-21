package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

// caso de uso: mover un proyecto a otra fase
public interface CambiarFaseUseCase {
    ProyectoDetalle cambiarFase(Long id, Fase fase);
}
