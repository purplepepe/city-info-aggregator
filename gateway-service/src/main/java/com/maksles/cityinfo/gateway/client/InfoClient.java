package com.maksles.cityinfo.gateway.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

// klient info-service (ciekawostki i kursy walut) - adres w spring.cloud.openfeign.client.config.info-service.url
@FeignClient(name = "info-service")
public interface InfoClient {

    @GetMapping("/internal/info")
    List<InfoItemResponseDto> getInfo(@RequestParam("lat") double lat,
                                      @RequestParam("lon") double lon,
                                      @RequestParam("lang") String lang,
                                      @RequestParam("limit") int limit);

    @GetMapping("/internal/fx")
    ExchangeRatesResponseDto getExchangeRates(@RequestParam("country") String country);
}