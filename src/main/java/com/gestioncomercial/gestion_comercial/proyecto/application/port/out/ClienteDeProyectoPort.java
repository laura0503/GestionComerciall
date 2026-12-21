package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

import java.util.Optional;

// nombre del cliente (vacío si no existe)
public interface ClienteDeProyectoPort {
    Optional<String> buscarNombre(Long clienteId);
}
