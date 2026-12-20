package com.maksles.cityinfo.gateway.controller;

import com.maksles.cityinfo.gateway.command.GetCityInfoCommand;
import com.maksles.cityinfo.gateway.dto.CityInfoDto;
import com.maksles.cityinfo.gateway.dto.ErrorDto;
import com.maksles.cityinfo.gateway.mapper.CityInfoMapper;
import com.maksles.cityinfo.gateway.service.CityInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// jedyny publiczny endpoint systemu
@Tag(name = "Cities", description = "Aggregated information about cities")
@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityInfoController {

    private final CityInfoService cityInfoService;
    private final CityInfoMapper cityInfoMapper;

    // komplet danych -> 200 OK, brak części danych -> 206 Partial Content
    @Operation(summary = "Get aggregated city information",
            description = "Returns location, current weather, nearby Wikipedia articles and exchange rate. "
                    + "If weather, info or exchange rate is unavailable, returns 206 with meta.degraded=true")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Complete response"),
            @ApiResponse(responseCode = "206", description = "Partial response - some data sources are unavailable"),
            @ApiResponse(responseCode = "400", description = "Invalid parameters",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "City not found",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "502", description = "City service is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    })
    @GetMapping(value = "/{city}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CityInfoDto> getCityInfo(
            @Parameter(description = "City name", example = "Lodz")
            @PathVariable("city") String city,
            @Parameter(description = "Language of Wikipedia articles", example = "pl")
            @RequestParam(value = "lang", defaultValue = "pl") String lang,
            @Parameter(description = "Units: metric or imperial", example = "metric")
            @RequestParam(value = "units", defaultValue = "metric") String units) {
        CityInfoDto cityInfo = cityInfoMapper.toDto(cityInfoService.getCityInfo(new GetCityInfoCommand(city, lang, units)));
        HttpStatus status = cityInfo.meta().degraded() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
        return ResponseEntity.status(status).body(cityInfo);
    }
}