package com.maksles.cityinfo.weather.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OpenMeteoCurrentDto(
        @JsonProperty("temperature_2m") double temperature,
        @JsonProperty("apparent_temperature") double apparentTemperature,
        @JsonProperty("weather_code") int weatherCode
) {
}
