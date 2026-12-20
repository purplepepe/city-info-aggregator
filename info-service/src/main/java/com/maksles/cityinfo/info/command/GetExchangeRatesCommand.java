package com.maksles.cityinfo.info.command;

import com.maksles.cityinfo.info.exception.ValidationException;

// dane wejściowe pobrania kursów walut - walidacja przy tworzeniu obiektu
public record GetExchangeRatesCommand(String country) {

    private static final String COUNTRY_CODE_PATTERN = "[a-zA-Z]{2}";

    public GetExchangeRatesCommand {
        if (country == null || !country.trim().matches(COUNTRY_CODE_PATTERN)) {
            throw new ValidationException("Country must be a two-letter ISO code");
        }
        // normalizacja: " pl " -> "PL"
        country = country.trim().toUpperCase();
    }
}