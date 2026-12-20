package com.maksles.cityinfo.gateway.client;

import java.time.Instant;

// jedna godzina prognozy z weather-service
public record ForecastHourResponseDto(
        Instant t,
        double temp
) {
}