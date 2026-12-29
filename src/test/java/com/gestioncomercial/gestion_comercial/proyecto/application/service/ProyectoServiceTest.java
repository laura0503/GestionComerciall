package com.gestioncomercial.gestion_comercial.proyecto.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.DatosProyecto;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ProyectoDetalle;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoResumen;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ClienteDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EspacioDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ProyectoRepositoryPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.service.ProyectoService;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// los mismos 6 casos de antes, ahora mockeando los PUERTOS
@ExtendWith(MockitoExtension.class)
class ProyectoServiceTest {
    @Mock
    private ProyectoRepositoryPort proyectoRepository;

    @Mock
    private ClienteDeProyectoPort clientes;

    @Mock
    private ContactoDeProyectoPort contactos;

    @Mock
    private EspacioDeProyectoPort espacios; // sin configurar devuelve un mapa vacío: proyectos sin espacios

    @InjectMocks
    private ProyectoService proyectoService;

    // recibe la fase, así cada test crea el proyecto en la fase que necesita (cliente 1, sin contacto)
    private Proyecto licencias(Fase fase) {
        return new Proyecto(1L, "50 licencias", new BigDecimal("12000.50"), fase, null, 1L, null);
    }

    // simula que la BD guarda y devuelve lo mismo con id 1
    private void guardarDevuelveConId() {
        when(proyectoRepository.guardar(any(Proyecto.class))).thenAnswer(invocacion -> {
            Proyecto o = invocacion.getArgument(0);
            return new Proyecto(1L, o.getTitulo(), o.getImporte(), o.getFase(), o.getFechaEntrega(),
                    o.getClienteId(), o.getContactoId());
        });
    }

    @Test
    @DisplayName("Un proyecto nuevo sin fase empieza en IDEA")
    void crearSinFaseEmpiezaEnIdea() {
        // fase = null y contactoId = null
        DatosProyecto datos = new DatosProyecto("50 licencias", new BigDecimal("12000.50"), null, null, 1L,
                null);
        when(clientes.buscarNombre(1L)).thenReturn(Optional.of("Acme"));
        guardarDevuelveConId();

        ProyectoDetalle resultado = proyectoService.crear(datos);

        assertEquals(Fase.IDEA, resultado.proyecto().getFase()); // fase por defecto
        assertEquals("Acme", resultado.clienteNombre());
        assertNull(resultado.proyecto().getContactoId()); // no tiene contacto
    }

    @Test
    @DisplayName("Un contacto de otro cliente lanza 400 y no guarda")
    void crearConContactoDeOtroCliente() {
        // proyecto para Acme (1) con Pepe (5), que es de Bar Pepe (2)
        DatosProyecto datos = new DatosProyecto("50 licencias", new BigDecimal("100"), null, null, 1L, 5L);
        when(clientes.buscarNombre(1L)).thenReturn(Optional.of("Acme"));
        when(contactos.buscar(5L)).thenReturn(Optional.of(new ContactoResumen(5L, "Pepe", 2L)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> proyectoService.crear(datos));
        assertEquals("El contacto 5 no pertenece al cliente 1", error.getMessage());
        verify(proyectoRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Un presupuesto negativo lanza 400 y no guarda")
    void crearConImporteNegativo() {
        DatosProyecto datos = new DatosProyecto("50 licencias", new BigDecimal("-5"), null, null, 1L, null);

        assertThrows(IllegalArgumentException.class, () -> proyectoService.crear(datos));
        verify(proyectoRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Una fecha de entrega pasada lanza 400 y no guarda")
    void crearConFechaPasada() {
        DatosProyecto datos = new DatosProyecto("Salón", new BigDecimal("6000"), null,
                LocalDate.now().minusDays(1), 1L, null);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> proyectoService.crear(datos));
        assertEquals("La fecha de entrega no puede ser anterior a hoy", error.getMessage());
        verify(proyectoRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Cambiar de fase solo cambia la fase")
    void cambiarFase() {
        when(proyectoRepository.buscarPorId(1L)).thenReturn(Optional.of(licencias(Fase.IDEA)));
        when(clientes.buscarNombre(1L)).thenReturn(Optional.of("Acme"));
        guardarDevuelveConId();

        ProyectoDetalle resultado = proyectoService.cambiarFase(1L, Fase.OBRA);

        assertEquals(Fase.OBRA, resultado.proyecto().getFase()); // la fase ha cambiado
        assertEquals("50 licencias", resultado.proyecto().getTitulo()); // el resto sigue igual
    }

    @Test
    @DisplayName("Cambiar a una fase nula lanza 400 y no guarda")
    void cambiarFaseNula() {
        when(proyectoRepository.buscarPorId(1L)).thenReturn(Optional.of(licencias(Fase.IDEA)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> proyectoService.cambiarFase(1L, null));
        assertEquals("La fase es obligatoria", error.getMessage());
        verify(proyectoRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Listar con fase solo busca las de esa fase")
    void listarPorFase() {
        when(proyectoRepository.buscarPorFase(Fase.DISENO, 0, 20, "id"))
                .thenReturn(new Pagina<>(List.of(licencias(Fase.DISENO)), 0, 20, 1, 1));
        when(clientes.buscarNombre(1L)).thenReturn(Optional.of("Acme"));

        Pagina<ProyectoDetalle> resultado = proyectoService.listar(Fase.DISENO, 0, 20, "id");

        assertEquals(1, resultado.contenido().size());
        assertEquals(Fase.DISENO, resultado.contenido().get(0).proyecto().getFase());
        assertEquals("Acme", resultado.contenido().get(0).clienteNombre());
        verify(proyectoRepository, never()).buscarTodos(anyInt(), anyInt(), anyString()); // no ha traído todos
    }
}
