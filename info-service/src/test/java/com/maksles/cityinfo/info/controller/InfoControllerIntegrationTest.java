package com.maksles.cityinfo.info.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// test całej ścieżki: kontroler -> serwis -> klient Feign -> WireMock udający Wikipedię
// szablon adresu też wskazuje na WireMocka - bez %s, więc język nie zmienia adresu
@SpringBootTest(properties = {"external-api.retry.period=10", "external-api.retry.max-period=50"})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(
        name = "wikipedia",
        filesUnderClasspath = "wiremock/wikipedia",
        baseUrlProperties = {"spring.cloud.openfeign.client.config.wikipedia.url", "wikipedia.base-url-template"}))
class InfoControllerIntegrationTest {

    private static final String API_URL = "/w/api.php";

    @InjectWireMock("wikipedia")
    private WireMockServer wireMock;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        wireMock.resetAll();   // każdy test zaczyna z czystymi stubami i licznikiem zapytań
        // cache pamięta odpowiedzi z poprzednich testów - każdy test zaczyna z pustym cache
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

    @Test
    void shouldReturnNearbyArticlesWhenWikipediaFindsThem() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(API_URL))
                .withQueryParam("ggscoord", equalTo("50.061400|19.938300"))
                .withQueryParam("ggslimit", equalTo("3"))
                .willReturn(okJsonResponse("geosearch/krakow.json")));

        mockMvc.perform(get("/internal/info")
                        .param("lat", "50.0614")
                        .param("lon", "19.9383"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("Rynek Główny w Krakowie"))
                .andExpect(jsonPath("$[0].snippet").value("Rynek Główny w Krakowie – główny plac Starego Miasta w Krakowie."))
                .andExpect(jsonPath("$[0].url").value("https://pl.wikipedia.org/wiki/Rynek_G%C5%82%C3%B3wny_w_Krakowie"))
                .andExpect(jsonPath("$[0].imageUrl").value("https://upload.wikimedia.org/rynek.jpg"))
                // artykuł bez miniatury -> imageUrl = null
                .andExpect(jsonPath("$[1].imageUrl").value(nullValue()));

        // zasady Wikimedia wymagają nagłówka User-Agent
        wireMock.verify(1, getRequestedFor(urlPathEqualTo(API_URL))
                .withHeader("User-Agent", containing("city-info-aggregator")));
    }

    @Test
    void shouldReturnEmptyListWhenWikipediaFindsNothing() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(API_URL))
                .willReturn(okJsonResponse("geosearch/no-results.json")));

        mockMvc.perform(get("/internal/info")
                        .param("lat", "-41.3")
                        .param("lon", "-112.7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldReturn400WithoutCallingWikipediaWhenLanguageIsInvalid() throws Exception {
        mockMvc.perform(get("/internal/info")
                        .param("lat", "50.0614")
                        .param("lon", "19.9383")
                        .param("lang", "evil.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Language must be a two-letter code"));

        // walidacja zatrzymała zapytanie, zanim poszło do Wikipedii
        wireMock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldReturn502WhenWikipediaFails() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(API_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/internal/info")
                        .param("lat", "50.0614")
                        .param("lon", "19.9383"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Unexpected error from external API"));

        // 500 jest ponawiane - 3 próby = external-api.retry.max-attempts
        wireMock.verify(3, getRequestedFor(urlPathEqualTo(API_URL)));
    }

    // cache: te same artykuły drugi raz obsłużone z pamięci, bez wołania Wikipedii
    @Test
    void shouldServeRepeatedRequestFromCacheWithoutCallingWikipediaAgain() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(API_URL))
                .willReturn(okJsonResponse("geosearch/krakow.json")));

        for (int request = 0; request < 2; request++) {
            mockMvc.perform(get("/internal/info")
                            .param("lat", "50.0614")
                            .param("lon", "19.9383"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));
        }

        wireMock.verify(1, getRequestedFor(urlPathEqualTo(API_URL)));
    }

    // odpowiedź 200 z treścią z pliku w __files
    private static ResponseDefinitionBuilder okJsonResponse(String bodyFile) {
        return aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBodyFile(bodyFile);
    }
}