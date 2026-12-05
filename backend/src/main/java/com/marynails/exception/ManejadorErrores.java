package com.marynails.exception;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionException;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Convierte los errores en respuestas claras (400) para el frontend. */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    // Cuando falla una validacion (@NotBlank, @Positive...): dice que campo fallo y por que
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errores.put(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errores);
    }

    // Cuando se rompe una regla del negocio (nombre repetido, servicio con citas...)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> reglaDeNegocio(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    // La base de datos no responde: es un fallo tecnico (503) y no se muestran detalles internos
    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public ResponseEntity<Map<String, String>> sinBaseDeDatos(Exception ex) {
        log.error("Base de datos no disponible", ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("message", "El servicio no está disponible en este momento. Intenta de nuevo."));
    }

    // El dato no cabe o rompe una restriccion de la base (monto enorme, texto muy largo)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> datoInvalido(DataIntegrityViolationException ex) {
        log.warn("Dato rechazado por la base", ex);
        return ResponseEntity.badRequest().body(Map.of("message", "Revisa los datos: hay un valor demasiado grande, muy largo o repetido."));
    }

    // Cualquier otro fallo de datos o de transaccion: se registra y no se muestran detalles internos
    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<Map<String, String>> falloTecnico(Exception ex) {
        log.error("Fallo tecnico de datos", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "No se pudo completar la operación. Intenta de nuevo."));
    }
}
