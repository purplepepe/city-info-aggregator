package com.maksles.cityinfo.gateway.dto;

import java.util.List;

// publiczna odpowiedź GET /api/cities/{city} - zgodna z kontraktem z treści zadania
public record CityInfoDto(
        CityDto city,
        WeatherDto weather,
        List<InfoItemDto> info,
        FxDto fx,
        MetaDto meta
) {
}