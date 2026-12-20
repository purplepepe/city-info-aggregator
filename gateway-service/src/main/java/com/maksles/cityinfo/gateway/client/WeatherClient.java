package com.maksles.cityinfo.gateway.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// klient weather-service - adres w spring.cloud.openfeign.client.config.weather-service.url
@FeignClient(name = "weather-service")
public interface WeatherClient {

    @GetMapping("/internal/weather")
    WeatherResponseDto getWeather(@RequestParam("lat") double lat,
                                  @RequestParam("lon") double lon,
                                  @RequestParam("units") String units);
}