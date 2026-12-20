package com.maksles.cityinfo.weather.dto;

import java.util.List;

// pogoda zwracana gateway-service
public record WeatherDto(
        double temp,
        double feelsLike,
        String condition,
        List<ForecastHourDto> forecastHours
) {
}