package com.maksles.cityinfo.gateway.client;

import java.util.List;

// odpowiedź weather-service
public record WeatherResponseDto(
        double temp,
        double feelsLike,
        String condition,
        List<ForecastHourResponseDto> forecastHours
) {
}