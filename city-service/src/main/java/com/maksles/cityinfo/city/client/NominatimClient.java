package com.maksles.cityinfo.city.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

// klient Nominatim - adres w spring.cloud.openfeign.client.config.nominatim.url
@FeignClient(name = "nominatim", configuration = NominatimClientConfig.class)
public interface NominatimClient {

    // featureType=city - szukamy tylko miejscowości, limit=1 - najlepsze dopasowanie
    @GetMapping("/search?format=jsonv2&addressdetails=1&featureType=city&limit=1")
    List<NominatimPlaceDto> search(@RequestParam("q") String query,
                                   @RequestParam("accept-language") String language);
}
