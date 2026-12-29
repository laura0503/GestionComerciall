package com.gestioncomercial.gestion_comercial.espacio.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gestioncomercial.gestion_comercial.compartido.CampoNoValidoException;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.DatosEspacio;
import com.gestioncomercial.gestion_comercial.espacio.application.port.out.EspacioRepositoryPort;
import com.gestioncomercial.gestion_comercial.espacio.application.port.out.ProyectoDeEspacioPort;
import com.gestioncomercial.gestion_comercial.espacio.application.service.EspacioService;
import com.gestioncomercial.gestion_comercial.espacio.domain.exception.EspacioNoEncontradoException;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.Colores;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.TipoEspacio;
import com.gestioncomercial.gestion_comercial.proyecto.domain.exception.ProyectoNoEncontradoException;

// tests unitarios de EspacioService: sin Spring ni BD, los puertos son mocks
@ExtendWith(MockitoExtension.class)
class EspacioServiceTest {

    @Mock
    private EspacioRepositoryPort espacioRepository;

    @Mock
    private ProyectoDeEspacioPort proyectos;

    @InjectMocks
    private EspacioService espacioService;

    private static final Colores AZULES = new Colores("#dce9f2", "#a87b55", "#3f5468", "#e9c27a");

    // "guardar" devuelve lo mismo que recibe (como haría la BD, pero sin id nuevo)
    private void guardarDevuelveLoMismo() {
        when(espacioRepository.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    @DisplayName("Crear sin colores le pone los de por defecto y quita el nombre en blanco")
    void crearSinColores() {
        when(proyectos.existe(1L)).thenReturn(true);
        guardarDevuelveLoMismo();

        Espacio espacio = espacioService.crear(1L, new DatosEspacio(TipoEspacio.SALON, "   ", null));

        assertEquals(Colores.porDefecto(), espacio.getColores()); // record: compara los 4 valores
        assertNull(espacio.getNombre());
        assertEquals(1L, espacio.getProyectoId());
    }

    @Test
    @DisplayName("Crear en un proyecto que no existe lanza 404 y no guarda")
    void crearEnProyectoInexistente() {
        when(proyectos.existe(99L)).thenReturn(false);

        assertThrows(ProyectoNoEncontradoException.class,
                () -> espacioService.crear(99L, new DatosEspacio(TipoEspacio.SALON, null, null)));
        verify(espacioRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Crear sin tipo lanza 400 con el error en el campo tipo")
    void crearSinTipo() {
        when(proyectos.existe(1L)).thenReturn(true);

        CampoNoValidoException error = assertThrows(CampoNoValidoException.class,
                () -> espacioService.crear(1L, new DatosEspacio(null, "Salón", null)));
        assertEquals("tipo", error.getCampo());
        verify(espacioRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Un color mal escrito no llega ni a crear el Colores")
    void colorMalEscrito() {
        CampoNoValidoException error = assertThrows(CampoNoValidoException.class,
                () -> new Colores("#dce9f2", "marron", "#3f5468", "#e9c27a"));
        assertEquals("suelo", error.getCampo());
    }

    @Test
    @DisplayName("Actualizar sin colores deja los que tenía")
    void actualizarSinColores() {
        Espacio cocina = new Espacio(5L, 1L, TipoEspacio.COCINA, null, AZULES);
        when(espacioRepository.buscarPorId(5L)).thenReturn(Optional.of(cocina));
        guardarDevuelveLoMismo();

        Espacio cambiado = espacioService.actualizar(1L, 5L,
                new DatosEspacio(TipoEspacio.COMEDOR, "Cocina-comedor", null));

        assertEquals(TipoEspacio.COMEDOR, cambiado.getTipo());
        assertEquals("Cocina-comedor", cambiado.getNombre());
        assertEquals(AZULES, cambiado.getColores());
    }

    @Test
    @DisplayName("No se puede tocar el espacio de OTRO proyecto: 404 y no se borra")
    void borrarEspacioDeOtroProyecto() {
        Espacio deOtro = new Espacio(5L, 2L, TipoEspacio.BANO, null, AZULES); // es del proyecto 2
        when(espacioRepository.buscarPorId(5L)).thenReturn(Optional.of(deOtro));

        assertThrows(EspacioNoEncontradoException.class, () -> espacioService.borrar(1L, 5L));
        verify(espacioRepository, never()).borrar(any());
    }
}
