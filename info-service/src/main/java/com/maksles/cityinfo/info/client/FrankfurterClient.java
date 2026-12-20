package com.maksles.cityinfo.info.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// klient Frankfurter - adres w spring.cloud.openfeign.client.config.frankfurter.url
@FeignClient(name = "frankfurter")
public interface FrankfurterClient {

    // base - waluta lokalna, symbols - waluty docelowe oddzielone przecinkiem, np. "EUR,USD"
    @GetMapping("/latest")
    FrankfurterRatesDto getLatestRates(@RequestParam("base") String baseCurrency,
                                       @RequestParam("symbols") String symbols);
}