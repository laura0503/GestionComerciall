package com.gestioncomercial.empresa.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.gestioncomercial.empresa.application.port.in.DatosEmpresa;

// datos que envía el cliente para crear o actualizar una empresa (sin id)
public record EmpresaRequest(
        @NotBlank(message = "El nombre de la empresa es obligatorio") @Size(max = 255) String nombre,
        @NotBlank(message = "El sector de la empresa es obligatorio") @Size(max = 255) String sector,
        @NotBlank(message = "La provincia de la empresa es obligatoria") @Size(max = 255) String provincia,
        @NotBlank(message = "El estado de la empresa es obligatorio") @Size(max = 255) String estado) {

    // JSON → datos que entiende el caso de uso
    public DatosEmpresa aDatos() {
        return new DatosEmpresa(nombre, sector, provincia, estado);
    }
}
