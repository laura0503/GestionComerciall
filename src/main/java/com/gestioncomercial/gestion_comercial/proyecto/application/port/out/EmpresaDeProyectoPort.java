package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

import java.util.Optional;

// nombre de la empresa (vacío si no existe)
public interface EmpresaDeProyectoPort {
    Optional<String> buscarNombre(Long empresaId);
}
