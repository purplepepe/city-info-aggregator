package com.maksles.cityinfo.info.command;

import com.maksles.cityinfo.info.exception.ValidationException;

// dane wejściowe pobrania ciekawostek - walidacja przy tworzeniu obiektu
public record GetInfoCommand(double lat, double lon, String lang, int limit) {

    private static final int MAX_LIMIT = 10;
    // język trafia do adresu serwera (https://{lang}.wikipedia.org),
    // dlatego dopuszczamy tylko dwie litery - nikt nie podstawi własnego adresu
    private static final String LANGUAGE_PATTERN = "[a-zA-Z]{2}";

    public GetInfoCommand {
        if (lat < -90 || lat > 90) {
            throw new ValidationException("Latitude must be between -90 and 90");
        }
        if (lon < -180 || lon > 180) {
            throw new ValidationException("Longitude must be between -180 and 180");
        }
        if (lang == null || !lang.trim().matches(LANGUAGE_PATTERN)) {
            throw new ValidationException("Language must be a two-letter code");
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new ValidationException("Limit must be between 1 and " + MAX_LIMIT);
        }
        // normalizacja: " PL " -> "pl"
        lang = lang.trim().toLowerCase();
    }
}