package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

import java.util.Optional;

// datos básicos de un contacto (vacío si no existe)
public interface ContactoDeProyectoPort {
    Optional<ContactoResumen> buscar(Long contactoId);
}
