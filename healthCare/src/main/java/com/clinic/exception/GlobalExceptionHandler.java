package com.clinic.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> handleBusinessException(BusinessException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of(
                    "status", 409,
                    "message", ex.getMessage()
                ));
    }
    @ExceptionHandler(PatientValidationException.class)
    public ResponseEntity<?> handlePatientValidationException(PatientValidationException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                    "status", 400,
                    "message", ex.getMessage()
                ));
    }
    @ExceptionHandler(AppointmentValidationException.class)
    public ResponseEntity<?> handleAppointmentValidationException(AppointmentValidationException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                    "status", 400,
                    "message", ex.getMessage()
                ));
    }
}