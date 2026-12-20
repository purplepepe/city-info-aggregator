package com.maksles.cityinfo.info.controller;

import com.maksles.cityinfo.info.command.GetExchangeRatesCommand;
import com.maksles.cityinfo.info.dto.ExchangeRatesDto;
import com.maksles.cityinfo.info.mapper.ExchangeRateMapper;
import com.maksles.cityinfo.info.service.ExchangeRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// endpoint wewnętrzny - wołany tylko przez gateway-service
@RestController
@RequestMapping("/internal/fx")
@RequiredArgsConstructor
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;
    private final ExchangeRateMapper exchangeRateMapper;

    @GetMapping
    public ExchangeRatesDto getExchangeRates(@RequestParam("country") String country) {
        return exchangeRateMapper.toDto(exchangeRateService.getExchangeRates(new GetExchangeRatesCommand(country)));
    }
}