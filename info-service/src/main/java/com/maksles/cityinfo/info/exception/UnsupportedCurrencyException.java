package com.maksles.cityinfo.info.exception;

// Frankfurter (dane EBC) nie publikuje kursów tej waluty
public class UnsupportedCurrencyException extends RuntimeException {

    public UnsupportedCurrencyException(String currency) {
        super("Exchange rates not available for currency: " + currency);
    }
}