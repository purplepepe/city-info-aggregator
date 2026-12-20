package com.maksles.cityinfo.gateway.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// publiczna odpowiedź GET /api/cities/{city}
// NON_NULL - część niedostępna (np. pogoda przy awarii) w ogóle nie pojawia się w odpowiedzi
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CityInfoDto(
        CityDto city,
        WeatherDto weather,
        List<InfoItemDto> info,
        FxDto fx,
        MetaDto meta
) {
}