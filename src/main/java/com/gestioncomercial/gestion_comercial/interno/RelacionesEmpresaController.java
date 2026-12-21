package com.gestioncomercial.gestion_comercial.interno;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence.ProyectoJpaRepository;

// endpoints INTERNOS: no son para personas ni para el frontend, sino para OTROS SERVICIOS.
// empresa-service (8081) los usa para saber si puede borrar una empresa.
// ("¿tiene actividades?" ya no se pregunta aquí: las actividades viven en actividad-service, 8082)
//
// - Responden solo true/false: no exponen datos de contactos ni proyectos.
// - No piden token (ver SecurityConfig): empresa-service no tiene uno.
// - Usan existsByEmpresaId directamente, SIN pasar por los services: así no se llama
//   de vuelta a empresa-service (ContactoService.listarPorEmpresa sí lo haría → círculo)
@RestController
@RequestMapping("/internal/empresas/{empresaId}")
public class RelacionesEmpresaController {

    private final ContactoJpaRepository contactoRepository;
    private final ProyectoJpaRepository proyectoRepository;

    public RelacionesEmpresaController(ContactoJpaRepository contactoRepository,
            ProyectoJpaRepository proyectoRepository) {
        this.contactoRepository = contactoRepository;
        this.proyectoRepository = proyectoRepository;
    }

    @GetMapping("/tiene-contactos")
    public boolean tieneContactos(@PathVariable Long empresaId) {
        return contactoRepository.existsByEmpresaId(empresaId);
    }

    @GetMapping("/tiene-proyectos")
    public boolean tieneProyectos(@PathVariable Long empresaId) {
        return proyectoRepository.existsByEmpresaId(empresaId);
    }
}
