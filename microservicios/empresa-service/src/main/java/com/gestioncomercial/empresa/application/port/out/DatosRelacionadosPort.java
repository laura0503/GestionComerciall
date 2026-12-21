package com.gestioncomercial.empresa.application.port.out;

// para borrar una empresa hay que saber si tiene cosas colgando.
// El núcleo pregunta solo eso, sin conocer los módulos de contactos, proyectos o citas
public interface DatosRelacionadosPort {
    boolean tieneContactos(Long empresaId);

    boolean tieneProyectos(Long empresaId);

    boolean tieneCitas(Long empresaId);
}
