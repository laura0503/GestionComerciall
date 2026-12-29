package com.gestioncomercial.gestion_comercial.interno;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ConsultarContactosUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ConsultarProyectosUseCase;

// endpoints INTERNOS: no son para personas ni para el frontend, sino para OTROS SERVICIOS.
// cliente-service (8081) los usa para saber si puede borrar un cliente.
// ("¿tiene citas?" ya no se pregunta aquí: las citas viven en cita-service, 8082)
//
// - Responden solo true/false: no exponen datos de contactos ni proyectos.
// - No piden token (ver SecurityConfig): cliente-service no tiene uno.
// - Solo miran nuestra base de datos: no se llama de vuelta a cliente-service (sería un círculo)
@RestController
@RequestMapping("/internal/clientes/{clienteId}")
public class RelacionesClienteController {

    private final ConsultarContactosUseCase contactos;
    private final ConsultarProyectosUseCase proyectos;

    public RelacionesClienteController(ConsultarContactosUseCase contactos, ConsultarProyectosUseCase proyectos) {
        this.contactos = contactos;
        this.proyectos = proyectos;
    }

    @GetMapping("/tiene-contactos")
    public boolean tieneContactos(@PathVariable Long clienteId) {
        return contactos.tieneContactos(clienteId);
    }

    @GetMapping("/tiene-proyectos")
    public boolean tieneProyectos(@PathVariable Long clienteId) {
        return proyectos.tieneProyectos(clienteId);
    }
}
