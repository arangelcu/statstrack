package dev.statstrack.common;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Sends our error keys (for example {@code model.notPublished}) in {@code message}; the UI translates them. */
@RestControllerAdvice
public class ApiErrorHandler {
    /** Bean validation failures name the offending fields instead of answering with an empty 400. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> onInvalid(MethodArgumentNotValidException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", 400);
        body.put("error", "Bad Request");
        body.put("message", "validation.failed");
        body.put("fields", e.getBindingResult().getFieldErrors().stream().map(f -> f.getField()).distinct().toList());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, Object>> onStatus(ResponseStatusException e) {
        HttpStatusCode code = e.getStatusCode();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", code.value());
        HttpStatus hs = HttpStatus.resolve(code.value());
        body.put("error", hs != null ? hs.getReasonPhrase() : "Error");
        if (e.getReason() != null) body.put("message", e.getReason());
        return ResponseEntity.status(code).body(body);
    }
}
