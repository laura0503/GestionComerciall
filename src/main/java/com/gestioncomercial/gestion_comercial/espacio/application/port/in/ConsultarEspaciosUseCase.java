package com.gestioncomercial.gestion_comercial.espacio.application.port.in;

import java.util.List;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;

// caso de uso: ver los espacios de un proyecto
public interface ConsultarEspaciosUseCase {
    List<Espacio> listar(Long proyectoId);
}