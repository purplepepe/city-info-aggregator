package com.maksles.cityinfo.weather.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// klient Open-Meteo - adres w spring.cloud.openfeign.client.config.open-meteo.url
@FeignClient(name = "open-meteo")
public interface OpenMeteoClient {

    // current - pogoda teraz, hourly + forecast_hours=24 - prognoza na 24 h, timezone=GMT - czas w UTC
    @GetMapping("/v1/forecast?current=temperature_2m,apparent_temperature,weather_code"
            + "&hourly=temperature_2m&forecast_hours=24&timezone=GMT")
    OpenMeteoForecastDto getForecast(@RequestParam("latitude") double latitude,
                                     @RequestParam("longitude") double longitude,
                                     @RequestParam("temperature_unit") String temperatureUnit);
}