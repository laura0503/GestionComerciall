package com.gestioncomercial.cita.application.port.in;

import java.util.List;
import java.time.LocalDate;
import com.gestioncomercial.cita.domain.model.Cita;

// caso de uso: leer citas (no modifica nada)
public interface ConsultarCitasUseCase {
    Cita buscarPorId(Long id);

    List<Cita> listarPorCliente(Long clienteId);

    List<Cita> listarVencidas(); // pendientes con fecha ya pasada

    List<Cita> listarEntre(LocalDate desde, LocalDate hasta); // los dos días incluidos

    boolean tieneCitas(Long clienteId); // lo pregunta cliente-service antes de borrar un cliente
}
