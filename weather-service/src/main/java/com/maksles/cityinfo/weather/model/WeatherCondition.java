package com.maksles.cityinfo.weather.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// opis pogody na podstawie kodu WMO, który zwraca Open-Meteo
@Getter
@RequiredArgsConstructor
public enum WeatherCondition {

    CLEAR("Clear"),
    PARTLY_CLOUDY("Partly cloudy"),
    CLOUDY("Cloudy"),
    FOG("Fog"),
    DRIZZLE("Drizzle"),
    RAIN("Rain"),
    SNOW("Snow"),
    THUNDERSTORM("Thunderstorm"),
    UNKNOWN("Unknown");

    private final String label;

    // grupujemy kody WMO w kilka czytelnych kategorii
    public static WeatherCondition fromCode(int code) {
        return switch (code) {
            case 0 -> CLEAR;
            case 1, 2 -> PARTLY_CLOUDY;
            case 3 -> CLOUDY;
            case 45, 48 -> FOG;
            case 51, 53, 55, 56, 57 -> DRIZZLE;
            case 61, 63, 65, 66, 67, 80, 81, 82 -> RAIN;
            case 71, 73, 75, 77, 85, 86 -> SNOW;
            case 95, 96, 99 -> THUNDERSTORM;
            default -> UNKNOWN;
        };
    }
}