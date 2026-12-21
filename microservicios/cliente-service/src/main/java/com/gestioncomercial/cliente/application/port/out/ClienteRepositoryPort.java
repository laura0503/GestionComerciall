package com.gestioncomercial.cliente.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;

// lo que el núcleo necesita para guardar/leer clientes (no sabe que existe JPA)
public interface ClienteRepositoryPort {
    Cliente guardar(Cliente cliente);

    List<Cliente> guardarTodos(List<Cliente> clientes);

    Optional<Cliente> buscarPorId(Long id);

    // una PÁGINA de clientes (no todos): página 0 = la primera
    Pagina<Cliente> buscarTodos(int pagina, int tamano, String ordenarPor);

    // filtros opcionales: si llega null, ese filtro no se aplica
    Pagina<Cliente> buscarConFiltros(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor);

    void borrar(Long id);
}
