package com.maksles.cityinfo.info.exception;

// nieznany kod kraju albo kraj bez własnej waluty (np. Antarktyda)
public class CurrencyNotFoundException extends RuntimeException {

    public CurrencyNotFoundException(String country) {
        super("Currency not found for country: " + country);
    }
}