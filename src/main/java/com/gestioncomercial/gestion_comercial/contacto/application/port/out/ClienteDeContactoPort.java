package com.gestioncomercial.gestion_comercial.contacto.application.port.out;

import java.util.Optional;

// lo único que el módulo Contacto necesita de los clientes: su nombre.
// Si el cliente no existe → Optional vacío (así sirve también para comprobar que existe)
public interface ClienteDeContactoPort {
    Optional<String> buscarNombre(Long clienteId);
}
