package com.gestioncomercial.gateway;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

// si un servicio no contesta a tiempo (read-timeout de 5 s) o está apagado, el gateway
// responde 504 Gateway Timeout con el MISMO formato de error que los servicios,
// en vez de un 500 genérico. No enseña direcciones ni puertos internos
@RestControllerAdvice
public class ErroresGatewayHandler {

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, Object>> servicioNoResponde(ResourceAccessException e) {
        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).body(Map.of(
                "status", HttpStatus.GATEWAY_TIMEOUT.value(),
                "mensaje", "El servicio no ha respondido a tiempo. Inténtalo más tarde",
                "fecha", LocalDateTime.now().toString()));
    }
}
