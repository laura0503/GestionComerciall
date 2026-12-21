package com.gestioncomercial.gestion_comercial.contacto.application.port.out;

// para borrar un contacto hay que saber si aparece en algun proyecto
public interface ProyectosDeContactoPort {
    boolean tieneProyectos(Long contactoId);
}
