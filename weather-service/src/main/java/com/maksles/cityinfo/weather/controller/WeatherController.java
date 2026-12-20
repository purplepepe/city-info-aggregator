package com.maksles.cityinfo.weather.controller;

import com.maksles.cityinfo.weather.command.GetWeatherCommand;
import com.maksles.cityinfo.weather.dto.ErrorDto;
import com.maksles.cityinfo.weather.dto.WeatherDto;
import com.maksles.cityinfo.weather.mapper.WeatherMapper;
import com.maksles.cityinfo.weather.service.WeatherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// endpoint wewnętrzny - wołany tylko przez gateway-service
@Tag(name = "Weather", description = "Internal endpoint with current weather for coordinates")
@RestController
@RequestMapping("/internal/weather")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;
    private final WeatherMapper weatherMapper;

    @Operation(summary = "Get current weather for coordinates")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current weather"),
            @ApiResponse(responseCode = "400", description = "Invalid coordinates or units",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "502", description = "Open-Meteo is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public WeatherDto getWeather(
            @Parameter(description = "Latitude", example = "51.7687")
            @RequestParam("lat") double lat,
            @Parameter(description = "Longitude", example = "19.4570")
            @RequestParam("lon") double lon,
            @Parameter(description = "Units: metric or imperial", example = "metric")
            @RequestParam(value = "units", defaultValue = "metric") String units) {
        return weatherMapper.toDto(weatherService.getWeather(new GetWeatherCommand(lat, lon, units)));
    }
}