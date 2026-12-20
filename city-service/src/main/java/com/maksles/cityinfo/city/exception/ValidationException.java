package com.maksles.cityinfo.city.exception;

public class ValidationException extends RuntimeException {

    //niepoprawne dane wejściowe
    public ValidationException(String message) {
        super(message);
    }
}
