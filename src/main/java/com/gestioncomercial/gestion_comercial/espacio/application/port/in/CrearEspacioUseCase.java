package com.gestioncomercial.gestion_comercial.espacio.application.port.in;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;

// caso de uso: añadir un espacio a un proyecto
public interface CrearEspacioUseCase {
    Espacio crear(Long proyectoId, DatosEspacio datos);
}