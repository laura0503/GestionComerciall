package com.gestioncomercial.cita.infrastructure.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestioncomercial.cita.infrastructure.persistence.CitaJpaRepository;

// endpoint INTERNO: no es para personas, sino para OTRO SERVICIO.
// cliente-service (8081) lo usa antes de borrar un cliente: "¿tiene citas?".
// Antes vivía en el monolito; ahora las citas están aquí, así que se pregunta aquí.
//
// - Responde solo true/false: no expone datos de las citas.
// - No pide token (ver SecurityConfig): cliente-service no tiene uno.
// - Usa existsByClienteId directamente, SIN pasar por CitaService: así no se
//   llama de vuelta a cliente-service (evita un círculo 8081 → 8082 → 8081)
@RestController
@RequestMapping("/internal/clientes/{clienteId}")
public class RelacionesClienteController {

    private final CitaJpaRepository citaRepository;

    public RelacionesClienteController(CitaJpaRepository citaRepository) {
        this.citaRepository = citaRepository;
    }

    @GetMapping("/tiene-citas")
    public boolean tieneCitas(@PathVariable Long clienteId) {
        return citaRepository.existsByClienteId(clienteId);
    }
}
