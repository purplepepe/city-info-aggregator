package com.maksles.cityinfo.gateway.command;

import com.maksles.cityinfo.gateway.exception.ValidationException;

import java.util.Set;

// dane wejściowe publicznego endpointu - walidujemy od razu w gateway,
// żeby nie wysyłać zbędnych zapytań do serwisów wewnętrznych
public record GetCityInfoCommand(String city, String lang, String units) {

    private static final int MAX_CITY_LENGTH = 100;
    private static final String LANGUAGE_PATTERN = "[a-zA-Z]{2}";
    private static final Set<String> SUPPORTED_UNITS = Set.of("metric", "imperial");

    public GetCityInfoCommand {
        if (city == null || city.isBlank()) {
            throw new ValidationException("City must not be blank");
        }
        if (city.trim().length() > MAX_CITY_LENGTH) {
            throw new ValidationException("City must not be longer than " + MAX_CITY_LENGTH + " characters");
        }
        if (lang == null || !lang.trim().matches(LANGUAGE_PATTERN)) {
            throw new ValidationException("Language must be a two-letter code");
        }
        if (units == null || !SUPPORTED_UNITS.contains(units.trim().toLowerCase())) {
            throw new ValidationException("Units must be metric or imperial");
        }
        // normalizacja: bez spacji, małe litery w języku i jednostkach
        city = city.trim();
        lang = lang.trim().toLowerCase();
        units = units.trim().toLowerCase();
    }
}