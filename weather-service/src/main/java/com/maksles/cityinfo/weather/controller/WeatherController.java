package com.maksles.cityinfo.weather.controller;

import com.maksles.cityinfo.weather.command.GetWeatherCommand;
import com.maksles.cityinfo.weather.dto.WeatherDto;
import com.maksles.cityinfo.weather.mapper.WeatherMapper;
import com.maksles.cityinfo.weather.service.WeatherService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// endpoint wewnętrzny - wołany tylko przez gateway-service
@RestController
@RequestMapping("/internal/weather")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;
    private final WeatherMapper weatherMapper;

    @GetMapping
    public WeatherDto getWeather(@RequestParam("lat") double lat,
                                 @RequestParam("lon") double lon,
                                 @RequestParam(value = "units", defaultValue = "metric") String units) {
        return weatherMapper.toDto(weatherService.getWeather(new GetWeatherCommand(lat, lon, units)));
    }
}