package com.maksles.cityinfo.weather.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// prognoza godzinowa - dwie równoległe listy: godziny i temperatury o tych samych indeksach
public record OpenMeteoHourlyDto(
        List<String> time,
        @JsonProperty("temperature_2m") List<Double> temperature
) {
}