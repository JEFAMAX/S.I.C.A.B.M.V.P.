package com.asistencia.sistema.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Datos de entrada inválidos (números mal formados, enums con typo, etc.)
    @ExceptionHandler({IllegalArgumentException.class, NumberFormatException.class})
    public ResponseEntity<Map<String, Object>> handleBadInput(Exception e) {
        log.error("Datos inválidos en la petición", e);
        return ResponseEntity.badRequest()
                .body(Map.of("success", false, "mensaje", "Los datos enviados no son válidos."));
    }

    // Campo requerido que llegó null y no se validó antes de usarlo
    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<Map<String, Object>> handleNpe(NullPointerException e) {
        log.error("Faltó un dato requerido en la petición", e);
        return ResponseEntity.internalServerError()
                .body(Map.of("success", false, "mensaje", "Faltó un dato requerido en la petición."));
    }

    // Índices fuera de rango (ej. paginación mal calculada)
    @ExceptionHandler(IndexOutOfBoundsException.class)
    public ResponseEntity<Map<String, Object>> handleIndex(IndexOutOfBoundsException e) {
        log.error("Parámetro fuera de rango", e);
        return ResponseEntity.badRequest()
                .body(Map.of("success", false, "mensaje", "Parámetro fuera de rango."));
    }

    // Cualquier otra excepción no controlada: nunca más un 500 silencioso sin JSON
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception e) {
        log.error("Error interno no controlado", e);
        return ResponseEntity.internalServerError()
                .body(Map.of("success", false, "mensaje", "Ocurrió un error interno. Contacte al soporte técnico."));
    }
}