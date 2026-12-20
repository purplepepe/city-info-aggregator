package com.maksles.cityinfo.info.controller;

import com.maksles.cityinfo.info.command.GetExchangeRatesCommand;
import com.maksles.cityinfo.info.dto.ErrorDto;
import com.maksles.cityinfo.info.dto.ExchangeRatesDto;
import com.maksles.cityinfo.info.mapper.ExchangeRateMapper;
import com.maksles.cityinfo.info.service.ExchangeRateService;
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
@Tag(name = "Exchange rates", description = "Internal endpoint with exchange rates for country currency")
@RestController
@RequestMapping("/internal/fx")
@RequiredArgsConstructor
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;
    private final ExchangeRateMapper exchangeRateMapper;

    @Operation(summary = "Get exchange rates for country currency")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Exchange rates found"),
            @ApiResponse(responseCode = "400", description = "Invalid country code",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Currency not found for country or not supported by exchange rate API",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class))),
            @ApiResponse(responseCode = "502", description = "Exchange rate API is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ExchangeRatesDto getExchangeRates(
            @Parameter(description = "ISO 3166-1 alpha-2 country code", example = "PL")
            @RequestParam("country") String country) {
        return exchangeRateMapper.toDto(exchangeRateService.getExchangeRates(new GetExchangeRatesCommand(country)));
    }
}