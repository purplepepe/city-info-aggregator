package com.maksles.cityinfo.city.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// osobna klasa, bo potrzebujemy innej konfiguracji limitu niż w pozostałych testach:
// 1 zapytanie na 10 s i brak czekania na wolne miejsce
@SpringBootTest(properties = {
        "nominatim.rate-limit.limit-for-period=1",
        "nominatim.rate-limit.refresh-period=10s",
        "nominatim.rate-limit.timeout=0s"})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(
        name = "nominatim",
        filesUnderClasspath = "wiremock/nominatim",
        baseUrlProperties = "spring.cloud.openfeign.client.config.nominatim.url"))
class NominatimRateLimitIntegrationTest {

    private static final String SEARCH_URL = "/search";

    @InjectWireMock("nominatim")
    private WireMockServer wireMock;

    @Autowired
    private MockMvc mockMvc;

    // dwa różne miasta (bez cache) - drugie zapytanie przekracza limit i nie trafia do Nominatim
    @Test
    void shouldReturn429WithoutCallingNominatimWhenRateLimitIsExceeded() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(SEARCH_URL))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("search/krakow.json")));

        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/internal/city").param("query", "warszawa"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value("Too many requests to geocoding API, try again later"));

        wireMock.verify(1, getRequestedFor(urlPathEqualTo(SEARCH_URL)));
    }
}