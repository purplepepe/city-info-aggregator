package com.maksles.cityinfo.gateway.model;

import com.maksles.cityinfo.gateway.client.CityResponseDto;
import com.maksles.cityinfo.gateway.client.ExchangeRatesResponseDto;
import com.maksles.cityinfo.gateway.client.InfoItemResponseDto;
import com.maksles.cityinfo.gateway.client.WeatherResponseDto;

import java.util.List;

// odpowiedzi wszystkich serwisów zebrane w jednym miejscu - kontroler zamienia je na CityInfoDto
public record CityAggregate(
        CityResponseDto city,
        WeatherResponseDto weather,
        List<InfoItemResponseDto> info,
        ExchangeRatesResponseDto fx,
        AggregateMeta meta
) {
}