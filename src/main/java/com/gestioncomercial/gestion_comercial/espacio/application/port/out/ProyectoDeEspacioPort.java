package com.gestioncomercial.gestion_comercial.espacio.application.port.out;

// lo único que espacio necesita saber de proyecto: si existe.
// Así el módulo espacio no depende de las clases de proyecto
public interface ProyectoDeEspacioPort {
    boolean existe(Long proyectoId);
}
