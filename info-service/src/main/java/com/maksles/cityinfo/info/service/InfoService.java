package com.maksles.cityinfo.info.service;

import com.maksles.cityinfo.info.client.WikipediaClient;
import com.maksles.cityinfo.info.client.WikipediaPageDto;
import com.maksles.cityinfo.info.client.WikipediaQueryDto;
import com.maksles.cityinfo.info.command.GetInfoCommand;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class InfoService {

    private final WikipediaClient wikipediaClient;
    private final String wikipediaBaseUrlTemplate;

    // konstruktor ręcznie, bo @Value nie przechodzi przez @RequiredArgsConstructor z Lomboka
    public InfoService(WikipediaClient wikipediaClient,
                       @Value("${wikipedia.base-url-template}") String wikipediaBaseUrlTemplate) {
        this.wikipediaClient = wikipediaClient;
        this.wikipediaBaseUrlTemplate = wikipediaBaseUrlTemplate;
    }

    // artykuły z Wikipedii w pobliżu miasta; brak artykułów -> pusta lista
    // cache: klucz to cały command
    @Cacheable(cacheNames = "articles")
    public List<WikipediaPageDto> getNearbyArticles(GetInfoCommand command) {
        return Optional.ofNullable(wikipediaClient.searchNearby(
                        toWikipediaUrl(command.lang()), toCoordinates(command), command.limit()).query())
                .map(WikipediaQueryDto::pages)
                .orElse(List.of());
    }

    // "pl" -> https://pl.wikipedia.org
    private URI toWikipediaUrl(String lang) {
        return URI.create(wikipediaBaseUrlTemplate.formatted(lang));
    }

    // format Wikipedii: "50.061400|19.938300"; Locale.ROOT - kropka zamiast przecinka
    private String toCoordinates(GetInfoCommand command) {
        return String.format(Locale.ROOT, "%.6f|%.6f", command.lat(), command.lon());
    }
}