package com.gestioncomercial.cita.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.time.LocalDate;
import com.gestioncomercial.cita.application.port.in.BorrarCitaUseCase;
import com.gestioncomercial.cita.application.port.in.CompletarCitaUseCase;
import com.gestioncomercial.cita.application.port.in.ConsultarCitasUseCase;
import com.gestioncomercial.cita.application.port.in.ModificarCitaUseCase;
import com.gestioncomercial.cita.application.port.in.RegistrarCitaUseCase;
import com.gestioncomercial.cita.application.port.out.CitaRepositoryPort;
import com.gestioncomercial.cita.application.port.out.ClienteConsultaPort;
import com.gestioncomercial.cita.domain.exception.CitaNoEncontradaException;
import com.gestioncomercial.cita.domain.model.Cita;
import com.gestioncomercial.cita.domain.model.TipoCita;

// implementa los 5 casos de uso (puertos IN) y usa los 2 puertos OUT.
// SIN @Service: el núcleo no conoce Spring
public class CitaService implements RegistrarCitaUseCase, CompletarCitaUseCase,
        ConsultarCitasUseCase, BorrarCitaUseCase, ModificarCitaUseCase {

    // puertos OUT: interfaces, no sabe quién hay detrás
    private final CitaRepositoryPort citaRepository;
    private final ClienteConsultaPort clienteConsulta;

    public CitaService(CitaRepositoryPort citaRepository, ClienteConsultaPort clienteConsulta) {
        this.citaRepository = citaRepository;
        this.clienteConsulta = clienteConsulta;
    }

    @Override
    public Cita registrar(TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha,
            Long clienteId, String responsable) {
        Cita cita = Cita.nueva(tipo, asunto, descripcion, fecha, clienteId, responsable);
        comprobarCliente(clienteId);
        return citaRepository.guardar(cita);
    }

    @Override
    public Cita modificar(Long id, TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha,
            Long clienteId, String responsable) {
        Cita cambiada = obtener(id).conDatos(tipo, asunto, descripcion, fecha, clienteId, responsable);
        comprobarCliente(clienteId);
        return citaRepository.guardar(cambiada);
    }

    @Override
    public Cita completar(Long id) {
        Cita cita = obtener(id);
        cita.completar();
        return citaRepository.guardar(cita);
    }

    @Override
    public Cita buscarPorId(Long id) {
        return obtener(id);
    }

    @Override
    public List<Cita> listarPorCliente(Long clienteId) {
        return citaRepository.buscarPorCliente(clienteId);
    }

    @Override
    public List<Cita> listarVencidas() {
        LocalDateTime ahora = LocalDateTime.now();
        return citaRepository.buscarPendientes().stream().filter(cita -> cita.estaVencida(ahora))
                .toList();
    }

    @Override
    public void borrar(Long id) {
        obtener(id); // si no existe → 404 (no borramos "a ciegas")
        citaRepository.borrar(id);
    }

    // método de ayuda: lo usan registrar y modificar
    private void comprobarCliente(Long clienteId) {
        if (!clienteConsulta.existeCliente(clienteId)) {
            throw new IllegalArgumentException("El cliente " + clienteId + " no existe");
        }
    }

    // método de ayuda: busca o lanza 404
    private Cita obtener(Long id) {
        return citaRepository.buscarPorId(id)
                .orElseThrow(() -> new CitaNoEncontradaException(id));
    }


    @Override
    public List<Cita> listarEntre(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha 'hasta' no puede ser anterior a 'desde'");
        }
        // hasta el inicio del día siguiente, para incluir entero el último día
        return citaRepository.buscarEntre(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }

    // solo mira nuestra BD: no llama a cliente-service (sería un círculo, es él quien pregunta)
    @Override
    public boolean tieneCitas(Long clienteId) {
        return citaRepository.existeDeCliente(clienteId);
    }
}
