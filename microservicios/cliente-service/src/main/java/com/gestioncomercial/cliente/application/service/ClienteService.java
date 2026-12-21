package com.gestioncomercial.cliente.application.service;

import java.util.List;
import java.util.Set;

import com.gestioncomercial.cliente.application.port.in.ActualizarClienteUseCase;
import com.gestioncomercial.cliente.application.port.in.BorrarClienteUseCase;
import com.gestioncomercial.cliente.application.port.in.ConsultarClientesUseCase;
import com.gestioncomercial.cliente.application.port.in.CrearClienteUseCase;
import com.gestioncomercial.cliente.application.port.in.DatosCliente;
import com.gestioncomercial.cliente.application.port.in.RepublicarClientesUseCase;
import com.gestioncomercial.cliente.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.cliente.application.port.out.ClienteRepositoryPort;
import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.gestioncomercial.cliente.domain.exception.ConflictoException;
import com.gestioncomercial.cliente.domain.exception.ClienteNoEncontradoException;
import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;

// implementa los 4 casos de uso. SIN @Service: el núcleo no conoce Spring
public class ClienteService implements CrearClienteUseCase, ConsultarClientesUseCase, ActualizarClienteUseCase,
        BorrarClienteUseCase, RepublicarClientesUseCase {

    private final ClienteRepositoryPort clienteRepository;
    private final DatosRelacionadosPort datosRelacionados;
    private final EventosClientePort eventos;

    public ClienteService(ClienteRepositoryPort clienteRepository, DatosRelacionadosPort datosRelacionados,
            EventosClientePort eventos) {
        this.clienteRepository = clienteRepository;
        this.datosRelacionados = datosRelacionados;
        this.eventos = eventos;
    }

    @Override
    public Cliente crear(DatosCliente datos) {
        Cliente creado = clienteRepository.guardar(aNuevo(datos)); // aNuevo valida (400 si falta algo)
        eventos.clienteCreado(creado); // después de guardar: ya tiene id
        return creado;
    }

    @Override
    public List<Cliente> crearLote(List<DatosCliente> lote) {
        if (lote == null || lote.isEmpty()) {
            throw new IllegalArgumentException("La lista de clientes no puede estar vacía");
        }
        // primero se crean (y validan) TODAS; si una falla, salta la excepción y no se
        // guarda ninguna
        List<Cliente> clientes = lote.stream().map(this::aNuevo).toList();
        List<Cliente> creados = clienteRepository.guardarTodos(clientes);
        creados.forEach(eventos::clienteCreado); // un evento por cada cliente
        return creados;
    }

    // campos por los que se puede ordenar (si no, la BD daría error 500 con un
    // campo inventado)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("id", "nombre", "sector", "provincia", "estado");
    private static final int TAMANO_MAXIMO = 100;

    @Override
    public Pagina<Cliente> listar(int pagina, int tamano, String ordenarPor) {
        validarPaginacion(pagina, tamano, ordenarPor); // 400 si algo no cuadra
        return clienteRepository.buscarTodos(pagina, tamano, ordenarPor);
    }

    // reglas de negocio de la paginación: protegen a la BD de peticiones absurdas
    private void validarPaginacion(int pagina, int tamano, String ordenarPor) {
        if (pagina < 0) {
            throw new IllegalArgumentException("La página no puede ser negativa");
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("El tamaño debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        if (!CAMPOS_ORDENABLES.contains(ordenarPor)) {
            throw new IllegalArgumentException("No se puede ordenar por '" + ordenarPor
                    + "'. Campos válidos: " + CAMPOS_ORDENABLES);
        }
    }

    @Override
    public Cliente buscarPorId(Long id) {
        return obtener(id);
    }

    @Override
    public Cliente actualizar(Long id, DatosCliente datos) {
        Cliente cliente = obtener(id); // 404 si no existe
        cliente.actualizar(datos.nombre(), datos.sector(), datos.provincia(), datos.estado()); // valida
        Cliente actualizado = clienteRepository.guardar(cliente);
        eventos.clienteActualizado(actualizado);
        return actualizado;
    }

    @Override
    public void borrar(Long id) {
        obtener(id); // 404 si no existe
        // no se borra si tiene datos relacionados → 409
        if (datosRelacionados.tieneContactos(id)) {
            throw new ConflictoException("No se puede borrar el cliente " + id + " porque tiene contactos");
        }
        if (datosRelacionados.tieneProyectos(id)) {
            throw new ConflictoException("No se puede borrar el cliente " + id + " porque tiene proyectos");
        }
        if (datosRelacionados.tieneCitas(id)) {
            throw new ConflictoException("No se puede borrar el cliente " + id + " porque tiene citas");
        }
        clienteRepository.borrar(id);
        eventos.clienteBorrado(id); // después de borrar: avisa a los demás servicios
    }

    @Override
    public int republicar() {
        // se recorren TODAS los clientes página a página (de 100 en 100, ordenadas por
        // id),
        // reutilizando la paginación: así nunca se cargan miles de clientes en memoria
        // de golpe
        int total = 0;
        int pagina = 0;
        Pagina<Cliente> actual;
        do {
            actual = clienteRepository.buscarTodos(pagina, TAMANO_MAXIMO, "id");
            // "Actualizada" y no "Creada": para los consumidores significa "guarda esto tal
            // cual"
            actual.contenido().forEach(eventos::clienteActualizado);
            total += actual.contenido().size();
            pagina++;
        } while (pagina < actual.totalPaginas());
        return total;
    }

    @Override
    public Pagina<Cliente> buscar(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor) {
        validarPaginacion(pagina, tamano, ordenarPor); // la MISMA validación que listar
        return clienteRepository.buscarConFiltros(nombre, sector, provincia, estado, pagina, tamano, ordenarPor);
    }

    // busca o lanza 404
    private Cliente obtener(Long id) {
        return clienteRepository.buscarPorId(id)
                .orElseThrow(() -> new ClienteNoEncontradoException(id));
    }

    // DatosCliente → Cliente nuevo (validado)
    private Cliente aNuevo(DatosCliente datos) {
        return Cliente.nuevo(datos.nombre(), datos.sector(), datos.provincia(), datos.estado());
    }
}
