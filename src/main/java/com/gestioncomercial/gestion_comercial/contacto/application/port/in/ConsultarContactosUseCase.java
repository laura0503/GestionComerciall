package com.gestioncomercial.gestion_comercial.contacto.application.port.in;

import java.util.List;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;

// caso de uso: leer contactos (no modifica nada)
public interface ConsultarContactosUseCase {
    // una página de contactos: el controller le pasa lo que llega en la URL
    Pagina<ContactoDetalle> listar(int pagina, int tamano, String ordenarPor);

    ContactoDetalle buscarPorId(Long id);

    List<ContactoDetalle> listarPorCliente(Long clienteId);

    boolean tieneContactos(Long clienteId); // lo pregunta cliente-service antes de borrar un cliente
}
