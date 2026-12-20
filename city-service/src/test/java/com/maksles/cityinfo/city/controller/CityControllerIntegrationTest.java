package com.maksles.cityinfo.city.controller;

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
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// test całej ścieżki: kontroler -> serwis -> klient Feign -> WireMock udający Nominatim
@SpringBootTest(properties = {
        "external-api.retry.period=10",
        "external-api.retry.max-period=50",
        // w tych testach limit nie przeszkadza - sam rate limiter testujemy w osobnej klasie
        "nominatim.rate-limit.limit-for-period=100"})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(
        name = "nominatim",
        filesUnderClasspath = "wiremock/nominatim",   // odpowiedzi z classpath:wiremock/nominatim/__files
        baseUrlProperties = "spring.cloud.openfeign.client.config.nominatim.url"))   // Feign woła WireMocka
class CityControllerIntegrationTest {

    private static final String SEARCH_URL = "/search";

    @InjectWireMock("nominatim")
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
    void shouldReturnCityWhenNominatimFindsIt() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .withQueryParam("q", equalTo("krakow"))
                .withQueryParam("accept-language", equalTo("pl"))
                .willReturn(okJsonResponse("search/krakow.json")));

        // spacje wokół nazwy - sprawdzamy też normalizację
        mockMvc.perform(get("/internal/city").param("query", "  krakow  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kraków"))
                .andExpect(jsonPath("$.country").value("PL"))
                .andExpect(jsonPath("$.lat").value(50.0619474))
                .andExpect(jsonPath("$.lon").value(19.9368564));

        // Nominatim wymaga nagłówka User-Agent
        wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_URL))
                .withHeader("User-Agent", containing("city-info-aggregator")));
    }

    @Test
    void shouldReturn404WhenNominatimFindsNothing() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .willReturn(okJsonResponse("search/empty.json")));

        mockMvc.perform(get("/internal/city").param("query", "xyzqwe123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("City not found: xyzqwe123"));
    }

    @Test
    void shouldReturn400WithoutCallingNominatimWhenQueryIsBlank() throws Exception {
        mockMvc.perform(get("/internal/city").param("query", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("City query must not be blank"));

        // walidacja zatrzymała zapytanie, zanim poszło do Nominatim
        wireMock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldReturn502WhenNominatimFails() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Unexpected error from geocoding API"));

        // 500 jest ponawiane - 3 próby = external-api.retry.max-attempts
        wireMock.verify(3, getRequestedFor(urlPathEqualTo(SEARCH_URL)));
    }

    // retry: pierwsza próba 503, druga się udaje
    @Test
    void shouldRetryAndReturnCityWhenNominatimRecoversAfter503() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL)).inScenario("retry")
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("recovered"));
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL)).inScenario("retry")
                .whenScenarioStateIs("recovered")
                .willReturn(okJsonResponse("search/krakow.json")));

        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kraków"));

        wireMock.verify(2, getRequestedFor(urlPathEqualTo(SEARCH_URL)));
    }

    // 429 (limit zapytań) też jest ponawiane - po 3 próbach 502
    @Test
    void shouldReturn502AfterAllRetriesWhenNominatimKeepsReturning429() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .willReturn(aResponse().withStatus(429)));

        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isBadGateway());

        wireMock.verify(3, getRequestedFor(urlPathEqualTo(SEARCH_URL)));
    }

    // 400 to błąd zapytania, nie awaria - ponowienie nic nie zmieni
    @Test
    void shouldNotRetryWhenNominatimReturns400() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .willReturn(aResponse().withStatus(400)));

        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isBadGateway());

        wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_URL)));
    }

    // cache: drugie zapytanie (inna wielkość liter) obsłużone z pamięci, bez wołania Nominatim
    @Test
    void shouldServeRepeatedQueryFromCacheWithoutCallingNominatimAgain() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .willReturn(okJsonResponse("search/krakow.json")));

        mockMvc.perform(get("/internal/city").param("query", "Krakow"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kraków"));

        wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_URL)));
    }

    // odpowiedź 200 z treścią z pliku w __files
    private static ResponseDefinitionBuilder okJsonResponse(String bodyFile) {
        return aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBodyFile(bodyFile);
    }
}