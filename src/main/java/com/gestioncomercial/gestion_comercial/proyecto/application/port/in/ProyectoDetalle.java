package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// lo que devuelven los casos de uso: el proyecto + los nombres que enseña la API
public record ProyectoDetalle(Proyecto proyecto, String empresaNombre, String contactoNombre) {
}
