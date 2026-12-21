package com.gestioncomercial.gestion_comercial.interno;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence.ProyectoJpaRepository;

// endpoints INTERNOS: no son para personas ni para el frontend, sino para OTROS SERVICIOS.
// cliente-service (8081) los usa para saber si puede borrar un cliente.
// ("¿tiene citas?" ya no se pregunta aquí: las citas viven en cita-service, 8082)
//
// - Responden solo true/false: no exponen datos de contactos ni proyectos.
// - No piden token (ver SecurityConfig): cliente-service no tiene uno.
// - Usan existsByClienteId directamente, SIN pasar por los services: así no se llama
//   de vuelta a cliente-service (ContactoService.listarPorCliente sí lo haría → círculo)
@RestController
@RequestMapping("/internal/clientes/{clienteId}")
public class RelacionesClienteController {

    private final ContactoJpaRepository contactoRepository;
    private final ProyectoJpaRepository proyectoRepository;

    public RelacionesClienteController(ContactoJpaRepository contactoRepository,
            ProyectoJpaRepository proyectoRepository) {
        this.contactoRepository = contactoRepository;
        this.proyectoRepository = proyectoRepository;
    }

    @GetMapping("/tiene-contactos")
    public boolean tieneContactos(@PathVariable Long clienteId) {
        return contactoRepository.existsByClienteId(clienteId);
    }

    @GetMapping("/tiene-proyectos")
    public boolean tieneProyectos(@PathVariable Long clienteId) {
        return proyectoRepository.existsByClienteId(clienteId);
    }
}
