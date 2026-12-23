package com.gestioncomercial.gestion_comercial.espacio.application.port.in;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;

// caso de uso: cambiar tipo, nombre o colores de un espacio
public interface ActualizarEspacioUseCase {
    Espacio actualizar(Long proyectoId, Long espacioId, DatosEspacio datos);
}