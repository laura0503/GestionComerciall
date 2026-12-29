package com.gestioncomercial.cita.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gestioncomercial.cita.application.port.out.CitaRepositoryPort;
import com.gestioncomercial.cita.application.port.out.ClienteConsultaPort;
import com.gestioncomercial.cita.domain.exception.CitaNoEncontradaException;
import com.gestioncomercial.cita.domain.exception.CitaYaCompletadaException;
import com.gestioncomercial.cita.domain.model.Cita;
import com.gestioncomercial.cita.domain.model.TipoCita;

// tests unitarios de citas: el servicio aislado, con los PUERTOS mockeados
@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    @Mock
    private CitaRepositoryPort citaRepository;

    @Mock
    private ClienteConsultaPort clienteConsulta;

    @InjectMocks
    private CitaService citaService;

    private static final LocalDateTime MANANA = LocalDateTime.now().plusDays(1);
    private static final LocalDateTime AYER = LocalDateTime.now().minusDays(1);

    // una llamada del cliente 1 con la fecha y el estado que necesite cada test
    private Cita llamada(Long id, LocalDateTime fecha, boolean completada) {
        return new Cita(id, TipoCita.LLAMADA, "Llamar a Ana", null, fecha, completada, 1L, null);
    }

    // simula que la BD guarda y devuelve la cita con id 1
    private void guardarDevuelveConId() {
        when(citaRepository.guardar(any(Cita.class))).thenAnswer(invocacion -> {
            Cita a = invocacion.getArgument(0);
            return new Cita(1L, a.getTipo(), a.getAsunto(), a.getDescripcion(), a.getFecha(),
                    a.isCompletada(), a.getClienteId(), a.getResponsable());
        });
    }

    @Test
    @DisplayName("Una cita nueva se guarda como pendiente")
    void registrarCita() {
        when(clienteConsulta.existeCliente(1L)).thenReturn(true);
        guardarDevuelveConId();

        Cita resultado = citaService.registrar(TipoCita.LLAMADA, "Llamar a Ana", null, MANANA, 1L, null);

        assertEquals(1L, resultado.getId());
        assertFalse(resultado.isCompletada()); // empieza sin completar
    }

    @Test
    @DisplayName("Registrar en un cliente que no existe lanza 400 y no guarda")
    void registrarEnClienteInexistente() {
        when(clienteConsulta.existeCliente(99L)).thenReturn(false);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> citaService.registrar(TipoCita.LLAMADA, "Llamar a Ana", null, MANANA, 99L, null));
        assertEquals("El cliente 99 no existe", error.getMessage());
        verify(citaRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Registrar sin asunto lanza 400 y ni siquiera consulta el cliente")
    void registrarSinAsunto() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> citaService.registrar(TipoCita.LLAMADA, "  ", null, MANANA, 1L, null));
        assertEquals("El asunto de la cita es obligatorio", error.getMessage());
        verify(clienteConsulta, never()).existeCliente(any()); // el dominio la rechaza antes
    }

    @Test
    @DisplayName("Pasar una cita a un cliente que no existe lanza 400 y no guarda")
    void modificarConClienteInexistente() {
        when(citaRepository.buscarPorId(1L)).thenReturn(Optional.of(llamada(1L, MANANA, false)));
        when(clienteConsulta.existeCliente(99L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> citaService.modificar(1L, TipoCita.VISITA, "Medir", null, MANANA, 99L, null));
        verify(citaRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Completar una cita pendiente la marca como completada")
    void completarCita() {
        when(citaRepository.buscarPorId(1L)).thenReturn(Optional.of(llamada(1L, MANANA, false)));
        guardarDevuelveConId();

        Cita resultado = citaService.completar(1L);

        assertTrue(resultado.isCompletada());
    }

    @Test
    @DisplayName("Completar una cita ya completada lanza 409 y no guarda")
    void completarDosVeces() {
        when(citaRepository.buscarPorId(1L)).thenReturn(Optional.of(llamada(1L, MANANA, true)));

        assertThrows(CitaYaCompletadaException.class, () -> citaService.completar(1L));
        verify(citaRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Vencidas solo devuelve las pendientes con fecha pasada")
    void listarVencidas() {
        // el repositorio devuelve las pendientes: una de ayer (vencida) y una de mañana (no)
        when(citaRepository.buscarPendientes())
                .thenReturn(List.of(llamada(1L, AYER, false), llamada(2L, MANANA, false)));

        List<Cita> resultado = citaService.listarVencidas();

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId()); // solo la de ayer
    }

    @Test
    @DisplayName("Borrar una cita que no existe lanza 404 y no borra")
    void borrarInexistente() {
        when(citaRepository.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(CitaNoEncontradaException.class, () -> citaService.borrar(99L));
        verify(citaRepository, never()).borrar(any());
    }
}
