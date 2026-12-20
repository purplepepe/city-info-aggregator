package com.maksles.cityinfo.weather.command;

import com.maksles.cityinfo.weather.exception.ValidationException;

import java.util.Set;

// dane wejściowe pobrania pogody - walidacja przy tworzeniu obiektu
public record GetWeatherCommand(double lat, double lon, String units) {

    private static final Set<String> SUPPORTED_UNITS = Set.of("metric", "imperial");

    public GetWeatherCommand {
        if (lat < -90 || lat > 90) {
            throw new ValidationException("Latitude must be between -90 and 90");
        }
        if (lon < -180 || lon > 180) {
            throw new ValidationException("Longitude must be between -180 and 180");
        }
        if (units == null || !SUPPORTED_UNITS.contains(units.trim().toLowerCase())) {
            throw new ValidationException("Units must be metric or imperial");
        }
        // normalizacja: "Metric " -> "metric"
        units = units.trim().toLowerCase();
    }
}