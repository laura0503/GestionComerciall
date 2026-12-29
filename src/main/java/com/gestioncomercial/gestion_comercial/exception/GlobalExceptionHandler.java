package com.gestioncomercial.gestion_comercial.exception;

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

// cada módulo tiene sus excepciones en su domain/exception
import com.gestioncomercial.gestion_comercial.compartido.ClienteNoEncontradoException;
import com.gestioncomercial.gestion_comercial.compartido.ConflictoException;
import com.gestioncomercial.gestion_comercial.contacto.domain.exception.ContactoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.espacio.domain.exception.EspacioNoEncontradoException;
import com.gestioncomercial.gestion_comercial.compartido.CampoNoValidoException;
import com.gestioncomercial.gestion_comercial.proyecto.domain.exception.ProyectoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.CredencialesInvalidasException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.SesionNoValidaException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.UsuarioDesactivadoException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.UsuarioNoEncontradoException;

// captura los errores de todos los controladores y decide el código HTTP
@RestControllerAdvice // --> Hace que la clase "vigile" todos los @RestController. Cuando cualquiera
                      // lanza un error que no captura, Spring mira aquí antes de responder 500
public class GlobalExceptionHandler {

    // no existe → 404
    @ExceptionHandler(ClienteNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> noEncontrada(ClienteNoEncontradoException e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage());
        // "Si se lanza un error de tipo X, ejecuta este método." Es como un catch para
        // toda la aplicación
    }

    // datos incorrectos → 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> datosInvalidos(IllegalArgumentException e) {
        return construir(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // un campo concreto no es válido → 400 con el error en su campo, como @Valid:
    // { "errores": { "fechaEntrega": "..." } }. Gana a IllegalArgumentException por ser más concreta
    @ExceptionHandler(CampoNoValidoException.class)
    public ResponseEntity<ErrorResponse> campoNoValido(CampoNoValidoException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(),
                "Hay datos no válidos", LocalDateTime.now(), Map.of(e.getCampo(), e.getMessage())));
    }

    // crea la respuesta para no repetir el mismo código en cada método
    private ResponseEntity<ErrorResponse> construir(HttpStatus status, String mensaje) {
        ErrorResponse error = new ErrorResponse(status.value(), mensaje, LocalDateTime.now());
        return ResponseEntity.status(status).body(error);
    }

    // contacto no existe → 404
    @ExceptionHandler(ContactoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> contactoNoEncontrado(ContactoNoEncontradoException e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // la operación choca con datos relacionados → 409
    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ErrorResponse> conflicto(ConflictoException e) {
        return construir(HttpStatus.CONFLICT, e.getMessage());
    }

    // red de seguridad: la BD rechaza la operación por una clave foránea → 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integridad(DataIntegrityViolationException e) {
        return construir(HttpStatus.CONFLICT, "La operación no se puede realizar porque hay datos relacionados");
    }

    // proyecto no existe → 404
    @ExceptionHandler(ProyectoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> proyectoNoEncontrada(ProyectoNoEncontradoException e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage());
    }
    // espacio no existe (o no es de ese proyecto) → 404
    @ExceptionHandler(EspacioNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> espacioNoEncontrado(EspacioNoEncontradoException e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /*
     * HttpStatus.NOT_FOUND Una constante de Spring que representa el 404. Es más
     * legible que escribir 404
     * status.value() Saca el número: NOT_FOUND.value() → 404
     * ResponseEntity Una respuesta HTTP completa: código + cuerpo (+ cabeceras)
     * .status(status) Pone el código HTTP
     * .body(error)
     * Pone el JSON
     */

    // (los errores de citas ya los gestiona cita-service)

    // login incorrecto → 401
    // no existe un usuario con ese id → 404
    @ExceptionHandler(UsuarioNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> usuarioNoEncontrado(UsuarioNoEncontradoException e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // contraseña correcta, pero el usuario está desactivado → 403
    @ExceptionHandler(UsuarioDesactivadoException.class)
    public ResponseEntity<ErrorResponse> usuarioDesactivado(UsuarioDesactivadoException e) {
        return construir(HttpStatus.FORBIDDEN, e.getMessage());
    }

    // el refresh token no existe, ya se usó o ha caducado → 401 (hay que volver a hacer login)
    @ExceptionHandler(SesionNoValidaException.class)
    public ResponseEntity<ErrorResponse> sesionNoValida(SesionNoValidaException e) {
        return construir(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponse> credencialesInvalidas(CredencialesInvalidasException e) {
        return construir(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // el JSON del body no se puede leer: mal escrito, o un valor que no encaja
    // (por ejemplo "fase": "INVENTADA" o "presupuesto": "mucho") → 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> jsonInvalido(HttpMessageNotReadableException e) {
        return construir(HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición no es válido: revisa el formato del JSON y los valores enviados");
    }

    // un valor de la URL no es del tipo esperado
    // (por ejemplo /api/clientes/abc o ?fase=INVENTADA) → 400
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return construir(HttpStatus.BAD_REQUEST,
                "El parámetro '" + e.getName() + "' tiene un valor no válido: '" + e.getValue() + "'");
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
