package com.gestioncomercial.cita.infrastructure.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.cita.infrastructure.persistence.CitaJpaRepository;

// endpoint INTERNO: no es para personas, sino para OTRO SERVICIO.
// empresa-service (8081) lo usa antes de borrar una empresa: "¿tiene citas?".
// Antes vivía en el monolito; ahora las citas están aquí, así que se pregunta aquí.
//
// - Responde solo true/false: no expone datos de las citas.
// - No pide token (ver SecurityConfig): empresa-service no tiene uno.
// - Usa existsByEmpresaId directamente, SIN pasar por CitaService: así no se
//   llama de vuelta a empresa-service (evita un círculo 8081 → 8082 → 8081)
@RestController
@RequestMapping("/internal/empresas/{empresaId}")
public class RelacionesEmpresaController {

    private final CitaJpaRepository citaRepository;

    public RelacionesEmpresaController(CitaJpaRepository citaRepository) {
        this.citaRepository = citaRepository;
    }

    @GetMapping("/tiene-citas")
    public boolean tieneCitas(@PathVariable Long empresaId) {
        return citaRepository.existsByEmpresaId(empresaId);
    }
}
