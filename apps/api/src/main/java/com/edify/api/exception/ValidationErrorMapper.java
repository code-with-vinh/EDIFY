package com.edify.api.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import jakarta.validation.ConstraintViolationException;

@Component
public class ValidationErrorMapper {

    public Map<String, Object> from(MethodArgumentNotValidException exception) {
        Map<String, Object> errors = new LinkedHashMap<>();

        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        return Map.of("fields", errors);
    }

    public Map<String, Object> from(ConstraintViolationException exception) {
        Map<String, Object> errors = new LinkedHashMap<>();

        exception.getConstraintViolations().forEach(violation ->
                errors.put(violation.getPropertyPath().toString(), violation.getMessage()));

        return Map.of("fields", errors);
    }
}
