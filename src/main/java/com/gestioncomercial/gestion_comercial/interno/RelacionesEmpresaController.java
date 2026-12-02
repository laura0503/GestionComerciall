package com.gestioncomercial.gestion_comercial.interno;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.gestion_comercial.actividad.infrastructure.persistence.ActividadJpaRepository;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;
import com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.persistence.OportunidadJpaRepository;

// endpoints INTERNOS: no son para personas ni para el frontend, sino para OTROS SERVICIOS.
// empresa-service (8081) los usa para saber si puede borrar una empresa.
//
// - Responden solo true/false: no exponen datos de contactos, oportunidades ni actividades.
// - No piden token (ver SecurityConfig): empresa-service no tiene uno.
// - Usan existsByEmpresaId directamente, SIN pasar por los services: así no se llama
//   de vuelta a empresa-service (ContactoService.listarPorEmpresa sí lo haría → círculo)
@RestController
@RequestMapping("/internal/empresas/{empresaId}")
public class RelacionesEmpresaController {

    private final ContactoJpaRepository contactoRepository;
    private final OportunidadJpaRepository oportunidadRepository;
    private final ActividadJpaRepository actividadRepository;

    public RelacionesEmpresaController(ContactoJpaRepository contactoRepository,
            OportunidadJpaRepository oportunidadRepository, ActividadJpaRepository actividadRepository) {
        this.contactoRepository = contactoRepository;
        this.oportunidadRepository = oportunidadRepository;
        this.actividadRepository = actividadRepository;
    }

    @GetMapping("/tiene-contactos")
    public boolean tieneContactos(@PathVariable Long empresaId) {
        return contactoRepository.existsByEmpresaId(empresaId);
    }

    @GetMapping("/tiene-oportunidades")
    public boolean tieneOportunidades(@PathVariable Long empresaId) {
        return oportunidadRepository.existsByEmpresaId(empresaId);
    }

    @GetMapping("/tiene-actividades")
    public boolean tieneActividades(@PathVariable Long empresaId) {
        return actividadRepository.existsByEmpresaId(empresaId);
    }
}
