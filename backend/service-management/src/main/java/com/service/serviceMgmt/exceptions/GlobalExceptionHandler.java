package com.service.serviceMgmt.exceptions;


import com.common.common_module.exception.BusinessException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.ErrorResponse;
import com.common.common_module.utility.UtilityMethods;
import com.mongodb.MongoWriteException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .code(ex.getCode())
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<?> response = ApiResponse.builder()
                .success(false)
                .error(error)
                .build();

        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .code("INTERNAL_SERVER_ERROR")
                .message("Something went wrong")
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<?> response = ApiResponse.builder()
                .success(false)
                .error(error)
                .build();

        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<?> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining(", "));
        ErrorResponse error = ErrorResponse.builder()
                .code("CONSTRAINT_VIOLATION")
                .message(message)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<?> response = ApiResponse.builder()
                .success(false)
                .error(error)
                .build();

        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        Throwable root = NestedExceptionUtils.getMostSpecificCause(ex);

        String message = "Data integrity violation";
        if (root instanceof MongoWriteException mongoEx
                && mongoEx.getError().getCode() == 11000) {

            String rawMessage = mongoEx.getError().getMessage();
            String field = UtilityMethods.extractMongoDuplicateField(rawMessage);

            if (field != null) {
                message = field.substring(0, 1).toUpperCase() + field.substring(1)
                        + " already exists";
            } else {
                message = "Duplicate value already exists";
            }
        }
        ErrorResponse error = ErrorResponse.builder()
                .code("DATA_INTEGRITY_VIOLATION")
                .message(message)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<?> response = ApiResponse.builder()
                .success(false)
                .error(error)
                .build();

        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationErrors(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ex.getBindingResult()
                .getGlobalErrors()
                .forEach(error -> errors.put(error.getObjectName(), error.getDefaultMessage()));

        ErrorResponse errorResponse = ErrorResponse.builder()
                .code("ARGUMENT_VIOLATION")
                .failedValidations(errors)
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<?> response = ApiResponse.builder()
                .success(Boolean.FALSE)
                .error(errorResponse)
                .build();

        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<?> handleNoElementException(
            NoSuchElementException ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .code("NO_ELEMENT_FOUND")
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .timestamp(Instant.now().toString())
                .build();

        ApiResponse<?> response = ApiResponse.builder()
                .success(false)
                .error(error)
                .build();

        log.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}

