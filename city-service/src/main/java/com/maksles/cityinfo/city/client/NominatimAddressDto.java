package com.maksles.cityinfo.city.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NominatimAddressDto(
        @JsonProperty("country_code") String countryCode
) {
}
