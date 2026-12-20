package com.maksles.cityinfo.gateway.dto;

public record CityDto(
        String name,
        String country,
        double lat,
        double lon
) {
}