package com.maksles.cityinfo.info.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;

// klient Wikipedii - parametr URI podmienia adres na wersję językową, np. https://en.wikipedia.org
@FeignClient(name = "wikipedia", configuration = WikipediaClientConfig.class)
public interface WikipediaClient {

    // generator=geosearch - artykuły w promieniu 10 km od współrzędnych
    // prop=extracts|pageimages|info - od razu opis (2 zdania), miniatura i link, bez dodatkowych zapytań
    @GetMapping("/w/api.php?action=query&format=json&formatversion=2"
            + "&generator=geosearch&ggsradius=10000"
            + "&prop=extracts|pageimages|info&exintro=1&explaintext=1&exsentences=2&exlimit=max"
            + "&piprop=thumbnail&pithumbsize=400&inprop=url")
    WikipediaResponseDto searchNearby(URI baseUrl,
                                      @RequestParam("ggscoord") String coordinates,
                                      @RequestParam("ggslimit") int limit);
}