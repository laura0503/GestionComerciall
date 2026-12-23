package com.gestioncomercial.gestion_comercial.espacio.application.port.in;

// caso de uso: quitar un espacio de un proyecto
public interface BorrarEspacioUseCase {
    void borrar(Long proyectoId, Long espacioId);
}
