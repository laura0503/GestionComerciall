package com.gestioncomercial.actividad.infrastructure.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.actividad.infrastructure.persistence.ActividadJpaRepository;

// endpoint INTERNO: no es para personas, sino para OTRO SERVICIO.
// empresa-service (8081) lo usa antes de borrar una empresa: "¿tiene actividades?".
// Antes vivía en el monolito; ahora las actividades están aquí, así que se pregunta aquí.
//
// - Responde solo true/false: no expone datos de las actividades.
// - No pide token (ver SecurityConfig): empresa-service no tiene uno.
// - Usa existsByEmpresaId directamente, SIN pasar por ActividadService: así no se
//   llama de vuelta a empresa-service (evita un círculo 8081 → 8082 → 8081)
@RestController
@RequestMapping("/internal/empresas/{empresaId}")
public class RelacionesEmpresaController {

    private final ActividadJpaRepository actividadRepository;

    public RelacionesEmpresaController(ActividadJpaRepository actividadRepository) {
        this.actividadRepository = actividadRepository;
    }

    @GetMapping("/tiene-actividades")
    public boolean tieneActividades(@PathVariable Long empresaId) {
        return actividadRepository.existsByEmpresaId(empresaId);
    }
}
