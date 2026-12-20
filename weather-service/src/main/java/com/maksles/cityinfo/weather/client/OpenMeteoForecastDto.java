package com.maksles.cityinfo.weather.client;

// cała odpowiedź Open-Meteo - interesuje nas pogoda bieżąca i godzinowa
public record OpenMeteoForecastDto(
        OpenMeteoCurrentDto current,
        OpenMeteoHourlyDto hourly
) {
}