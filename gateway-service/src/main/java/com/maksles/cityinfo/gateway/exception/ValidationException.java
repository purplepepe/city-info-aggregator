package com.maksles.cityinfo.gateway.exception;

// niepoprawne dane wejściowe
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}