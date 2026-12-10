package com.gestioncomercial.actividad.infrastructure.exception;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

// forma del JSON de error que recibe el cliente
// "errores" solo aparece cuando hay datos no válidos (@Valid): { "nombre": "es obligatorio", ... }.
// En el resto de errores es null y, gracias a @JsonInclude, ni siquiera sale en el JSON
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(int status, String mensaje, LocalDateTime fecha, Map<String, String> errores) {

    // el error de siempre, sin lista de campos
    public ErrorResponse(int status, String mensaje, LocalDateTime fecha) {
        this(status, mensaje, fecha, null);
    }

    // si ponemos record , vamosa recotrtar hacer elineas de private, de
    // costrucutortes , de getter , con una solo la linea hacemos todo
}
