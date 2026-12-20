package com.maksles.cityinfo.city.exception;

public class CityNotFoundException extends RuntimeException {

    public CityNotFoundException(String query) {
        super("City not found: " + query);
    }
}
