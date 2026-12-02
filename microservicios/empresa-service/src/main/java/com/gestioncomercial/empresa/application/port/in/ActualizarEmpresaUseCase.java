package com.gestioncomercial.empresa.application.port.in;

import com.gestioncomercial.empresa.domain.model.Empresa;

// caso de uso: cambiar los datos de una empresa
public interface ActualizarEmpresaUseCase {
    Empresa actualizar(Long id, DatosEmpresa datos);
}
