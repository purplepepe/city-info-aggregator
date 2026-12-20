package com.maksles.cityinfo.gateway.exception;

// city-service nie znalazł miasta
public class CityNotFoundException extends RuntimeException {

    public CityNotFoundException(String city) {
        super("City not found: " + city);
    }
}