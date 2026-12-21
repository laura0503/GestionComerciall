package com.gestioncomercial.cliente.application.port.out;

// para borrar un cliente hay que saber si tiene cosas colgando.
// El núcleo pregunta solo eso, sin conocer los módulos de contactos, proyectos o citas
public interface DatosRelacionadosPort {
    boolean tieneContactos(Long clienteId);

    boolean tieneProyectos(Long clienteId);

    boolean tieneCitas(Long clienteId);
}
