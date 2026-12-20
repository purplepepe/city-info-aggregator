package com.maksles.cityinfo.gateway.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// klient city-service - adres w spring.cloud.openfeign.client.config.city-service.url
@FeignClient(name = "city-service")
public interface CityClient {

    @GetMapping("/internal/city")
    CityResponseDto findCity(@RequestParam("query") String query,
                             @RequestParam("lang") String lang);
}