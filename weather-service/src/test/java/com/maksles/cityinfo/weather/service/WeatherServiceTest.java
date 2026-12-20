package com.maksles.cityinfo.weather.service;

import com.maksles.cityinfo.weather.client.OpenMeteoClient;
import com.maksles.cityinfo.weather.client.OpenMeteoCurrentDto;
import com.maksles.cityinfo.weather.client.OpenMeteoForecastDto;
import com.maksles.cityinfo.weather.client.OpenMeteoHourlyDto;
import com.maksles.cityinfo.weather.command.GetWeatherCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

// test jednostkowy - bez Springa, klient Open-Meteo zastąpiony mockiem
@ExtendWith(MockitoExtension.class)
class WeatherServiceTest {

    private static final OpenMeteoForecastDto FORECAST = new OpenMeteoForecastDto(
            new OpenMeteoCurrentDto(18.4, 17.9, 3),
            new OpenMeteoHourlyDto(List.of("2025-09-23T12:00"), List.of(19.2)));

    @Mock
    private OpenMeteoClient openMeteoClient;

    @InjectMocks
    private WeatherService weatherService;

    // mock odpowie tylko na "celsius" - inny parametr zakończy test błędem
    @Test
    void shouldRequestCelsiusForMetricUnits() {
        when(openMeteoClient.getForecast(50.06, 19.94, "celsius")).thenReturn(FORECAST);

        OpenMeteoForecastDto result = weatherService.getWeather(new GetWeatherCommand(50.06, 19.94, "metric"));

        assertThat(result).isEqualTo(FORECAST);
    }

    @Test
    void shouldRequestFahrenheitForImperialUnits() {
        when(openMeteoClient.getForecast(50.06, 19.94, "fahrenheit")).thenReturn(FORECAST);

        OpenMeteoForecastDto result = weatherService.getWeather(new GetWeatherCommand(50.06, 19.94, "imperial"));

        assertThat(result).isEqualTo(FORECAST);
    }
}