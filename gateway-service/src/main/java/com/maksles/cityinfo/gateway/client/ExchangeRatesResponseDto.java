package com.maksles.cityinfo.gateway.client;

import java.util.Map;

// kursy walut z info-service
public record ExchangeRatesResponseDto(
        String localCurrency,
        Map<String, Double> rates,
        String source
) {
}