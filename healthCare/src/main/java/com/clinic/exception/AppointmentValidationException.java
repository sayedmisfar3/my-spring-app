package com.clinic.exception;

public class AppointmentValidationException extends RuntimeException {
    public AppointmentValidationException(String message) {
        super(message);
    }
    public AppointmentValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
