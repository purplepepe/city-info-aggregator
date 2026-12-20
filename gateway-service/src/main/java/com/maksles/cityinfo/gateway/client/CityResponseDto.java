package com.maksles.cityinfo.gateway.client;

// odpowiedź city-service
public record CityResponseDto(
        String name,
        String country,
        double lat,
        double lon
) {
}