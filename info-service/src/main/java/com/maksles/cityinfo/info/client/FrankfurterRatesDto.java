package com.maksles.cityinfo.info.client;

import java.util.Map;

// odpowiedź Frankfurtera: waluta bazowa, data kursów i kursy
public record FrankfurterRatesDto(
        String base,
        String date,
        Map<String, Double> rates
) {
}