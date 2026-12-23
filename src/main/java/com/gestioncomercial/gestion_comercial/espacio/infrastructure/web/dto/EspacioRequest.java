package com.gestioncomercial.gestion_comercial.espacio.infrastructure.web.dto;

import com.gestioncomercial.gestion_comercial.espacio.application.port.in.DatosEspacio;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.Colores;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.TipoEspacio;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// cuerpo para crear o cambiar un espacio:
// { "tipo": "SALON", "nombre": "Salón", "pared": "#c9cdb4", "suelo": "#b98d62", ... }
// Los colores son opcionales, pero van los 4 o ninguno
public record EspacioRequest(
        @NotNull(message = "El tipo de espacio es obligatorio") TipoEspacio tipo,
        @Size(max = 255) String nombre,
        String pared,
        String suelo,
        String muebles,
        String detalles) {

    // JSON → datos del caso de uso. Si viene algún color, Colores comprueba los 4 (→ 400 en el que falle)
    public DatosEspacio aDatos() {
        boolean sinColores = pared == null && suelo == null && muebles == null && detalles == null;
        Colores colores = sinColores ? null : new Colores(pared, suelo, muebles, detalles);
        return new DatosEspacio(tipo, nombre, colores);
    }
}
