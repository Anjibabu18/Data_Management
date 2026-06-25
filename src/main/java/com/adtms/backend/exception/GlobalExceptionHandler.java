package com.adtms.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        Map<String, Object> error = new HashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.NOT_FOUND.value());
        error.put("error", "Not Found");
        error.put("message", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex) {
        Map<String, Object> error = new HashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.BAD_REQUEST.value());
        error.put("error", "Bad Request");
        error.put("message", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, Object> error = new HashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.BAD_REQUEST.value());
        error.put("error", "Validation Error");
        
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((err) -> {
            String fieldName = ((FieldError) err).getField();
            String errorMessage = err.getDefaultMessage();
            fieldErrors.put(fieldName, errorMessage);
        });
        error.put("details", fieldErrors);
        
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        Map<String, Object> error = new HashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.FORBIDDEN.value());
        error.put("error", "Forbidden");
        error.put("message", "Access Denied: You do not have permissions to perform this action.");
        return new ResponseEntity<>(error, HttpStatus.FORBIDDEN);
    }

    private String getConstraintErrorMessage(Throwable ex) {
        Throwable cause = ex;
        while (cause != null) {
            String causeMsg = cause.getMessage();
            if (causeMsg != null) {
                String causeMsgLower = causeMsg.toLowerCase();
                if (causeMsgLower.contains("foreign key") || 
                    causeMsgLower.contains("constraint fails") ||
                    causeMsgLower.contains("foreignkey") || 
                    causeMsgLower.contains("constraint violation") ||
                    causeMsgLower.contains("constraint violation exception")) {
                    
                    if (causeMsgLower.contains("`sales`") || causeMsgLower.contains("sales")) {
                        return "Cannot delete this record because it has associated sales invoices.";
                    } else if (causeMsgLower.contains("`purchases`") || causeMsgLower.contains("purchases")) {
                        return "Cannot delete this record because it has associated purchase records.";
                    } else if (causeMsgLower.contains("`payments`") || causeMsgLower.contains("payments")) {
                        return "Cannot delete this record because it has associated transaction payments.";
                    } else if (causeMsgLower.contains("`customers`") || causeMsgLower.contains("customers")) {
                        return "Cannot delete this record because it is referenced by a customer.";
                    } else if (causeMsgLower.contains("`suppliers`") || causeMsgLower.contains("suppliers")) {
                        return "Cannot delete this record because it is referenced by a supplier.";
                    } else {
                        return "Cannot delete or modify record. It is currently referenced by other active logs or database records.";
                    }
                }
            }
            cause = cause.getCause();
        }
        return null;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        Map<String, Object> error = new HashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.CONFLICT.value());
        error.put("error", "Conflict");
        
        String message = getConstraintErrorMessage(ex);
        if (message == null) {
            message = "Cannot delete or modify record. It is currently referenced by other active logs or database records.";
        }
        
        error.put("message", message);
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        String constraintMsg = getConstraintErrorMessage(ex);
        if (constraintMsg != null) {
            Map<String, Object> error = new HashMap<>();
            error.put("timestamp", LocalDateTime.now());
            error.put("status", HttpStatus.CONFLICT.value());
            error.put("error", "Conflict");
            error.put("message", constraintMsg);
            return new ResponseEntity<>(error, HttpStatus.CONFLICT);
        }

        Map<String, Object> error = new HashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        error.put("error", "Internal Server Error");
        error.put("message", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
