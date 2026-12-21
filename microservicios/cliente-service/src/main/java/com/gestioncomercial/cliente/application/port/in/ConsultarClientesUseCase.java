package com.gestioncomercial.cliente.application.port.in;

import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;

// caso de uso: leer clientes (no modifica nada)
public interface ConsultarClientesUseCase {
    // una página de clientes: el controller le pasa lo que llega en la URL
    Pagina<Cliente> listar(int pagina, int tamano, String ordenarPor);

    Cliente buscarPorId(Long id);

    // filtros opcionales (nombre, provincia) + paginación
    Pagina<Cliente> buscar(String nombre, String provincia,
            int pagina, int tamano, String ordenarPor);
}
