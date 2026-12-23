package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ProyectoDetalle;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EspacioPrincipal;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// datos que devuelve la API al cliente (el mismo JSON de siempre)
public record ProyectoResponse(Long id, String titulo, BigDecimal presupuesto, Fase fase,
        LocalDate fechaEntrega, Long clienteId, String clienteNombre, Long contactoId,
        String contactoNombre, EspacioPrincipal espacio) { // espacio: el primero, o null

    // resultado del caso de uso → DTO
    public static ProyectoResponse desde(ProyectoDetalle detalle) {
        Proyecto o = detalle.proyecto();
        return new ProyectoResponse(
                o.getId(),
                o.getTitulo(),
                o.getImporte(),
                o.getFase(),
                o.getFechaEntrega(),
                o.getClienteId(),
                detalle.clienteNombre(),
                o.getContactoId(), // puede ser null: el contacto es opcional
                detalle.contactoNombre(),
                detalle.espacio());
    }
}
