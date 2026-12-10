package com.gestioncomercial.actividad.infrastructure.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.LocalDateTime;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.gestioncomercial.actividad.domain.exception.ActividadNoEncontradaException;
import com.gestioncomercial.actividad.domain.exception.ActividadYaCompletadaException;

// captura los errores de todos los controladores y decide el código HTTP
@RestControllerAdvice
public class GlobalExceptionHandler {

    // la actividad no existe → 404
    @ExceptionHandler(ActividadNoEncontradaException.class)
    public ResponseEntity<ErrorResponse> actividadNoEncontrada(ActividadNoEncontradaException e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // completar una actividad que ya está completada → 409
    @ExceptionHandler(ActividadYaCompletadaException.class)
    public ResponseEntity<ErrorResponse> actividadYaCompletada(ActividadYaCompletadaException e) {
        return construir(HttpStatus.CONFLICT, e.getMessage());
    }

    // datos incorrectos (y "la empresa X no existe") → 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> datosInvalidos(IllegalArgumentException e) {
        return construir(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // red de seguridad: la BD rechaza la operación → 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integridad(DataIntegrityViolationException e) {
        return construir(HttpStatus.CONFLICT, "La operación no se puede realizar porque hay datos relacionados");
    }

    // el JSON del body no se puede leer (por ejemplo "tipo": "INVENTADO") → 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> jsonInvalido(HttpMessageNotReadableException e) {
        return construir(HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición no es válido: revisa el formato del JSON y los valores enviados");
    }

    // un valor de la URL no es del tipo esperado (por ejemplo /api/actividades/abc)
    // → 400
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return construir(HttpStatus.BAD_REQUEST,
                "El parámetro '" + e.getName() + "' tiene un valor no válido: '" + e.getValue() + "'");
    }

    // crea la respuesta para no repetir el mismo código en cada método
    private ResponseEntity<ErrorResponse> construir(HttpStatus status, String mensaje) {
        ErrorResponse error = new ErrorResponse(status.value(), mensaje, LocalDateTime.now());
        return ResponseEntity.status(status).body(error);
    }

    // @Valid: algún campo del JSON no cumple sus anotaciones (@NotBlank, @Email...) → 400 con TODOS
    // los campos que fallan a la vez: { "errores": { "nombre": "...", "email": "..." } }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> datosNoValidos(MethodArgumentNotValidException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(campo -> errores.putIfAbsent(campo.getField(), campo.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(),
                "Hay datos no válidos", LocalDateTime.now(), errores));
    }
}
