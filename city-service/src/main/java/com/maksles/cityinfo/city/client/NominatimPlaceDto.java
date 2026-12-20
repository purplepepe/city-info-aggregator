package com.maksles.cityinfo.city.client;

public record NominatimPlaceDto(
        String name,
        String lat,
        String lon,
        NominatimAddressDto address
) {
}
