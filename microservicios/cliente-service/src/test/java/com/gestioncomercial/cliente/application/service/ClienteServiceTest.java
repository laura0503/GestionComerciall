package com.gestioncomercial.cliente.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gestioncomercial.cliente.application.port.in.DatosCliente;
import com.gestioncomercial.cliente.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.cliente.application.port.out.ClienteRepositoryPort;
import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.gestioncomercial.cliente.domain.exception.ClienteNoEncontradoException;
import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;
import com.gestioncomercial.cliente.domain.exception.ConflictoException;

// los mismos 7 casos de antes, pero ahora se mockean los PUERTOS (interfaces), no los repositorios JPA
@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {
    @Mock
    private ClienteRepositoryPort clienteRepository;

    @Mock
    private DatosRelacionadosPort datosRelacionados;

    // el puerto de eventos (Kafka) también se simula: así se comprueba QUÉ se avisa
    @Mock
    private EventosClientePort eventos;

    @InjectMocks
    private ClienteService clienteService;

    private DatosCliente datosAcme() {
        return new DatosCliente("Acme", null, null, "Madrid");
    }

    private Cliente acme() {
        return new Cliente(1L, "Acme", null, null, "Madrid");
    }

    @Test
    @DisplayName("Crear un cliente correcto lo guarda y lo devuelve con id")
    void crearClienteCorrecta() {
        // la "BD" devuelve el cliente con id 1 (Cliente no tiene setId: se crea otra con el id)
        when(clienteRepository.guardar(any(Cliente.class))).thenAnswer(invocacion -> {
            Cliente e = invocacion.getArgument(0);
            return new Cliente(1L, e.getNombre(), e.getTelefono(), e.getEmail(), e.getProvincia());
        });

        Cliente resultado = clienteService.crear(datosAcme());

        assertEquals(1L, resultado.getId());
        assertEquals("Acme", resultado.getNombre());
        assertEquals("Madrid", resultado.getProvincia());
    }

    @Test
    @DisplayName("Crear un cliente sin provincia lanza 400 y no guarda")
    void crearSinProvincia() {
        DatosCliente datos = new DatosCliente("Acme", null, null, "");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> clienteService.crear(datos));
        assertEquals("La provincia del cliente es obligatoria", error.getMessage());
        verify(clienteRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("Crear un lote vacío lanza 400")
    void crearLoteVacio() {
        assertThrows(IllegalArgumentException.class, () -> clienteService.crearLote(List.of()));
        verify(clienteRepository, never()).guardarTodos(anyList());
    }

    @Test
    @DisplayName("Si un cliente del lote no es válida, no se guarda ninguna")
    void crearLoteConUnaInvalida() {
        DatosCliente sinNombre = new DatosCliente("", null, null, "Sevilla");
        List<DatosCliente> lote = List.of(datosAcme(), sinNombre); // la segunda está mal

        assertThrows(IllegalArgumentException.class, () -> clienteService.crearLote(lote));
        verify(clienteRepository, never()).guardarTodos(anyList()); // ni siquiera la primera
    }

    @Test
    @DisplayName("Buscar un cliente que no existe lanza 404")
    void buscarPorIdInexistente() {
        when(clienteRepository.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(ClienteNoEncontradoException.class, () -> clienteService.buscarPorId(99L));
    }

    @Test
    @DisplayName("Borrar un cliente con contactos lanza 409 y no lo borra")
    void borrarConContactos() {
        when(clienteRepository.buscarPorId(1L)).thenReturn(Optional.of(acme()));
        when(datosRelacionados.tieneContactos(1L)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> clienteService.borrar(1L));
        verify(clienteRepository, never()).borrar(any());
        verify(eventos, never()).clienteBorrado(any()); // no se ha borrado: no se avisa
    }

    @Test
    @DisplayName("Borrar un cliente con citas lanza 409 y no lo borra")
    void borrarConCitas() {
        when(clienteRepository.buscarPorId(1L)).thenReturn(Optional.of(acme()));
        when(datosRelacionados.tieneContactos(1L)).thenReturn(false);
        when(datosRelacionados.tieneProyectos(1L)).thenReturn(false);
        when(datosRelacionados.tieneCitas(1L)).thenReturn(true);

        ConflictoException error = assertThrows(ConflictoException.class, () -> clienteService.borrar(1L));
        assertEquals("No se puede borrar el cliente 1 porque tiene citas", error.getMessage());
        verify(clienteRepository, never()).borrar(any());
    }

    @Test
    @DisplayName("Borrar un cliente sin contactos, proyectos ni citas lo borra")
    void borrarSinDatosRelacionados() {
        when(clienteRepository.buscarPorId(1L)).thenReturn(Optional.of(acme()));
        when(datosRelacionados.tieneContactos(1L)).thenReturn(false);
        when(datosRelacionados.tieneProyectos(1L)).thenReturn(false);
        when(datosRelacionados.tieneCitas(1L)).thenReturn(false);

        clienteService.borrar(1L);

        verify(clienteRepository).borrar(1L);
        verify(eventos).clienteBorrado(1L); // y avisa a los demás servicios
    }

    @Test
    @DisplayName("Crear un cliente publica el evento ClienteCreado con el cliente ya guardado (con id)")
    void crearPublicaEvento() {
        Cliente guardado = acme(); // la que devuelve la "BD", ya con id 1
        when(clienteRepository.guardar(any(Cliente.class))).thenReturn(guardado);

        clienteService.crear(datosAcme());

        verify(eventos).clienteCreado(guardado);
    }

    @Test
    @DisplayName("Crear un cliente inválido NO publica ningún evento")
    void crearInvalidoNoPublica() {
        DatosCliente sinProvincia = new DatosCliente("Acme", null, null, null);

        assertThrows(IllegalArgumentException.class, () -> clienteService.crear(sinProvincia));
        verifyNoInteractions(eventos);
    }

    @Test
    @DisplayName("Crear un lote publica un evento ClienteCreado por cada cliente")
    void crearLotePublicaUnEventoPorCliente() {
        Cliente uno = new Cliente(1L, "Uno", null, null, "Madrid");
        Cliente dos = new Cliente(2L, "Dos", null, null, "Sevilla");
        when(clienteRepository.guardarTodos(anyList())).thenReturn(List.of(uno, dos));

        clienteService.crearLote(List.of(datosAcme(), datosAcme()));

        verify(eventos).clienteCreado(uno);
        verify(eventos).clienteCreado(dos);
    }

    @Test
    @DisplayName("Actualizar un cliente publica el evento ClienteActualizado")
    void actualizarPublicaEvento() {
        when(clienteRepository.buscarPorId(1L)).thenReturn(Optional.of(acme()));
        when(clienteRepository.guardar(any(Cliente.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Cliente actualizado = clienteService.actualizar(1L,
                new DatosCliente("Acme SL", null, null, "Madrid"));

        verify(eventos).clienteActualizado(actualizado);
        assertEquals("Acme SL", actualizado.getNombre());
    }

    @Test
    @DisplayName("Republicar recorre TODAS las páginas y publica un evento por cada cliente")
    void republicarRecorreTodasLasPaginas() {
        // 3 clientes repartidas en 2 páginas (el repositorio simulado decide el reparto)
        Cliente uno = new Cliente(1L, "Uno", null, null, "Madrid");
        Cliente dos = new Cliente(2L, "Dos", null, null, "Sevilla");
        Cliente tres = new Cliente(3L, "Tres", null, null, "Bilbao");
        when(clienteRepository.buscarTodos(0, 100, "id")).thenReturn(new Pagina<>(List.of(uno, dos), 0, 100, 3, 2));
        when(clienteRepository.buscarTodos(1, 100, "id")).thenReturn(new Pagina<>(List.of(tres), 1, 100, 3, 2));

        int publicadas = clienteService.republicar();

        assertEquals(3, publicadas);
        verify(eventos).clienteActualizado(uno);
        verify(eventos).clienteActualizado(dos);
        verify(eventos).clienteActualizado(tres);
    }

    @Test
    @DisplayName("Republicar sin clientes no publica nada y devuelve 0")
    void republicarSinClientes() {
        when(clienteRepository.buscarTodos(0, 100, "id")).thenReturn(new Pagina<>(List.of(), 0, 100, 0, 0));

        assertEquals(0, clienteService.republicar());
        verifyNoInteractions(eventos);
    }
}
