package com.gestioncomercial.cliente.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gestioncomercial.cliente.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.cliente.application.port.out.ClienteRepositoryPort;
import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;

// la paginación en el SERVICIO: pasa los datos al puerto y rechaza las peticiones absurdas
@ExtendWith(MockitoExtension.class)
class ClientePaginacionTest {
    @Mock
    private ClienteRepositoryPort clienteRepository;

    @Mock
    private DatosRelacionadosPort datosRelacionados;

    // el puerto de eventos (Kafka) también se simula: así se comprueba QUÉ se avisa
    @Mock
    private EventosClientePort eventos;

    @InjectMocks
    private ClienteService clienteService;

    private Pagina<Cliente> paginaDeEjemplo() {
        // página 1 (la segunda) de tamaño 2, con 5 clientes en total → 3 páginas
        return new Pagina<>(List.of(
                new Cliente(3L, "Cesa", "Tecnología", "Madrid", "Cliente"),
                new Cliente(4L, "Dalia", "Retail", "Sevilla", "Potencial")),
                1, 2, 5, 3);
    }

    @Test
    @DisplayName("Listar con datos correctos devuelve la página que da el repositorio")
    void listarCorrecto() {
        when(clienteRepository.buscarTodos(1, 2, "nombre")).thenReturn(paginaDeEjemplo());

        Pagina<Cliente> resultado = clienteService.listar(1, 2, "nombre");

        assertEquals(2, resultado.contenido().size());
        assertEquals(5, resultado.totalElementos());
        assertEquals(3, resultado.totalPaginas());
    }

    @Test
    @DisplayName("Buscar con filtros pasa los filtros Y la paginación al repositorio")
    void buscarCorrecto() {
        when(clienteRepository.buscarConFiltros(null, null, "Madrid", null, 1, 2, "provincia"))
                .thenReturn(paginaDeEjemplo());

        Pagina<Cliente> resultado = clienteService.buscar(null, null, "Madrid", null, 1, 2, "provincia");

        assertEquals(1, resultado.pagina());
    }

    // cada fila: página, tamaño, campo de orden → todos son INVÁLIDOS (400)
    @ParameterizedTest(name = "page={0}, size={1}, sort={2} → error")
    @CsvSource({
            "-1, 20,  nombre",   // página negativa
            "0,  0,   nombre",   // tamaño 0
            "0,  101, nombre",   // tamaño mayor que el máximo (100)
            "0,  20,  patata",   // campo que no existe
            "0,  20,  password"  // campo que no se permite
    })
    @DisplayName("Listar con datos inválidos da error y NO llega a la base de datos")
    void listarInvalido(int pagina, int tamano, String ordenarPor) {
        assertThrows(IllegalArgumentException.class,
                () -> clienteService.listar(pagina, tamano, ordenarPor));

        verify(clienteRepository, never()).buscarTodos(anyInt(), anyInt(), anyString());
    }

    @Test
    @DisplayName("Buscar también valida la paginación")
    void buscarInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> clienteService.buscar("Acme", null, null, null, 0, 500, "nombre"));
    }

    @Test
    @DisplayName("Pagina.map convierte el contenido y conserva los números")
    void mapConservaLosTotales() {
        Pagina<String> nombres = paginaDeEjemplo().map(Cliente::getNombre);

        assertEquals(List.of("Cesa", "Dalia"), nombres.contenido());
        assertEquals(1, nombres.pagina());
        assertEquals(2, nombres.tamano());
        assertEquals(5, nombres.totalElementos());
        assertEquals(3, nombres.totalPaginas());
    }
}
