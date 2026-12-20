package com.maksles.cityinfo.gateway.dto;

import java.time.Instant;

public record ForecastHourDto(
        Instant t,
        double temp
) {
}