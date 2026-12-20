package com.maksles.cityinfo.city.controller;

import com.maksles.cityinfo.city.command.FindCityCommand;
import com.maksles.cityinfo.city.dto.CityDto;
import com.maksles.cityinfo.city.dto.ErrorDto;
import com.maksles.cityinfo.city.mapper.CityMapper;
import com.maksles.cityinfo.city.service.CityService;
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

// endpoint wewnętrzny wołany tylko przez gateway-service
@Tag(name = "City", description = "Internal geocoding endpoint")
@RestController
@RequestMapping("/internal/city")
@RequiredArgsConstructor
public class CityController {

    private final CityService cityService;
    private final CityMapper cityMapper;

    @Operation(summary = "Find city coordinates by name")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "City found"),
            @ApiResponse(responseCode = "400", description = "Invalid query",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "City not found",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit for geocoding API exceeded",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "502", description = "Nominatim is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public CityDto findCity(
            @Parameter(description = "City name to search for", example = "Lodz")
            @RequestParam("query") String query,
            @Parameter(description = "Language of returned city name", example = "pl")
            @RequestParam(value = "lang", defaultValue = "pl") String lang) {
        return cityMapper.toDto(cityService.findCity(new FindCityCommand(query, lang)));
    }
}