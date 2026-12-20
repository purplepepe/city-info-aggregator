package com.maksles.cityinfo.weather.dto;

import java.time.Instant;

// jedna godzina prognozy - nazwy pól zgodne z kontraktem API ("t", "temp")
public record ForecastHourDto(
        Instant t,
        double temp
) {
}