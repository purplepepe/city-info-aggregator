package com.maksles.cityinfo.weather.service;

import com.maksles.cityinfo.weather.client.OpenMeteoClient;
import com.maksles.cityinfo.weather.client.OpenMeteoForecastDto;
import com.maksles.cityinfo.weather.command.GetWeatherCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private static final String IMPERIAL_UNITS = "imperial";

    private final OpenMeteoClient openMeteoClient;

    @Cacheable(cacheNames = "weather")
    public OpenMeteoForecastDto getWeather(GetWeatherCommand command) {
        return openMeteoClient.getForecast(command.lat(), command.lon(), toTemperatureUnit(command.units()));
    }

    // nasze jednostki (metric/imperial) -> parametr Open-Meteo (celsius/fahrenheit)
    private String toTemperatureUnit(String units) {
        return IMPERIAL_UNITS.equals(units) ? "fahrenheit" : "celsius";
    }
}