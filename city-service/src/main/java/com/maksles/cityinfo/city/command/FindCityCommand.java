package com.maksles.cityinfo.city.command;

import com.maksles.cityinfo.city.exception.ValidationException;

// dane wejściowe wyszukiwania miasta - walidacja przy tworzeniu obiektu
public record FindCityCommand(String query, String lang) {

    private static final int MAX_QUERY_LENGTH = 100;

    public FindCityCommand {
        if (query == null || query.isBlank()) {
            throw new ValidationException("City query must not be blank");
        }
        if (query.trim().length() > MAX_QUERY_LENGTH) {
            throw new ValidationException("City query must not be longer than " + MAX_QUERY_LENGTH + " characters");
        }
        if (lang == null || lang.isBlank()) {
            throw new ValidationException("Language must not be blank");
        }
        // normalizacja: bez spacji na początku i końcu
        query = query.trim();
        lang = lang.trim();
    }
}
