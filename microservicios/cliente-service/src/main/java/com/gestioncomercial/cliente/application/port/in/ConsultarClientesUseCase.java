package com.gestioncomercial.cliente.application.port.in;

import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;

// caso de uso: leer clientes (no modifica nada)
public interface ConsultarClientesUseCase {
    // una página de clientes: el controller le pasa lo que llega en la URL
    Pagina<Cliente> listar(int pagina, int tamano, String ordenarPor);

    Cliente buscarPorId(Long id);

    // filtros opcionales (provincia, sector...) + paginación. Sustituye a los
    // antiguos /provincia/{p} y /sector/{s}, que no estaban paginados
    Pagina<Cliente> buscar(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor);
}
