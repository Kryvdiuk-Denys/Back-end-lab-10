package com.coworking.booking.controller;

import com.coworking.booking.ResourceNotFoundException;
import com.coworking.booking.WorkspaceNotFoundException;
import com.coworking.booking.WorkspaceServiceUnavailableException;
import com.coworking.booking.WorkspaceCircuitOpenException;
import com.coworking.booking.WorkspaceRequestFailedException;
import com.coworking.booking.async.AsyncProcessingUnavailableException;
import com.coworking.booking.idempotency.IdempotencyKeyConflictException;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(assignableTypes = {
        WorkspaceRestProxyController.class,
        BookingRestController.class,
        AdminRestController.class
})
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(WorkspaceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> workspaceNotFound(WorkspaceNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(WorkspaceServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> workspaceUnavailable(WorkspaceServiceUnavailableException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(WorkspaceCircuitOpenException.class)
    public ResponseEntity<Map<String, Object>> workspaceCircuitOpen(WorkspaceCircuitOpenException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(WorkspaceRequestFailedException.class)
    public ResponseEntity<Map<String, Object>> workspaceRequestFailed(WorkspaceRequestFailedException ex) {
        return error(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    @ExceptionHandler(IdempotencyKeyConflictException.class)
    public ResponseEntity<Map<String, Object>> idempotencyKeyConflict(IdempotencyKeyConflictException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<Map<String, Object>> badRequest(Exception ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> forbidden(AccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler({AsyncProcessingUnavailableException.class, TaskRejectedException.class})
    public ResponseEntity<Map<String, Object>> asyncUnavailable(RuntimeException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
