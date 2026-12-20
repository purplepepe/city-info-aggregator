package com.maksles.cityinfo.weather.exception;

// niepoprawne dane wejściowe
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}