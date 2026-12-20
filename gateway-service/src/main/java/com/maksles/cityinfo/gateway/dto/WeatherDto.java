package com.maksles.cityinfo.gateway.dto;

import java.util.List;

public record WeatherDto(
        double temp,
        double feelsLike,
        String condition,
        List<ForecastHourDto> forecastHours
) {
}