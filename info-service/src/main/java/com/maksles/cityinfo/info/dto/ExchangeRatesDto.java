package com.maksles.cityinfo.info.dto;

import java.util.Map;

// kursy waluty lokalnej - nazwy pól zgodne z kontraktem API ("fx" w odpowiedzi gateway)
public record ExchangeRatesDto(
        String localCurrency,
        Map<String, Double> rates,
        String source
) {
}