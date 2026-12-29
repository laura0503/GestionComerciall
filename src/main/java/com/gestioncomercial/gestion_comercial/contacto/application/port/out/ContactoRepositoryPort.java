package com.gestioncomercial.gestion_comercial.contacto.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.domain.model.Contacto;

// lo que el núcleo necesita para guardar/leer contactos
public interface ContactoRepositoryPort {
    Contacto guardar(Contacto contacto);

    Optional<Contacto> buscarPorId(Long id);

    // una PÁGINA de contactos (no todos): página 0 = la primera
    Pagina<Contacto> buscarTodos(int pagina, int tamano, String ordenarPor);

    List<Contacto> buscarPorCliente(Long clienteId);

    boolean existeDeCliente(Long clienteId); // ¿tiene alguno ese cliente?

    void borrar(Long id);
}
