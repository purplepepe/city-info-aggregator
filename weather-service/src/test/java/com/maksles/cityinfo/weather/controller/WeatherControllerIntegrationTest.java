package com.maksles.cityinfo.weather.controller;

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
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// test całej ścieżki: kontroler -> serwis -> klient Feign -> WireMock udający Open-Meteo
@SpringBootTest(properties = {"external-api.retry.period=10", "external-api.retry.max-period=50"})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(
        name = "open-meteo",
        filesUnderClasspath = "wiremock/open-meteo",   // odpowiedzi z classpath:wiremock/open-meteo/__files
        baseUrlProperties = "spring.cloud.openfeign.client.config.open-meteo.url"))   // Feign woła WireMocka
class WeatherControllerIntegrationTest {

    private static final String FORECAST_URL = "/v1/forecast";

    @InjectWireMock("open-meteo")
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
    void shouldReturnWeatherWhenOpenMeteoResponds() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(FORECAST_URL))
                .withQueryParam("latitude", equalTo("50.0619"))
                .withQueryParam("longitude", equalTo("19.9369"))
                .withQueryParam("temperature_unit", equalTo("celsius"))
                .willReturn(okJsonResponse("forecast/krakow.json")));

        mockMvc.perform(get("/internal/weather")
                        .param("lat", "50.0619")
                        .param("lon", "19.9369"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temp").value(18.4))
                .andExpect(jsonPath("$.feelsLike").value(17.9))
                .andExpect(jsonPath("$.condition").value("Cloudy"))
                // dwie listy z Open-Meteo połączone w listę obiektów, czas w UTC
                .andExpect(jsonPath("$.forecastHours", hasSize(3)))
                .andExpect(jsonPath("$.forecastHours[0].t").value("2025-09-23T12:00:00Z"))
                .andExpect(jsonPath("$.forecastHours[0].temp").value(19.2));

        // sprawdzamy, że prosimy o prognozę na 24 h w UTC
        wireMock.verify(1, getRequestedFor(urlPathEqualTo(FORECAST_URL))
                .withQueryParam("forecast_hours", equalTo("24"))
                .withQueryParam("timezone", equalTo("GMT")));
    }

    @Test
    void shouldRequestFahrenheitWhenUnitsAreImperial() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(FORECAST_URL))
                .withQueryParam("temperature_unit", equalTo("fahrenheit"))
                .willReturn(okJsonResponse("forecast/krakow.json")));

        mockMvc.perform(get("/internal/weather")
                        .param("lat", "50.0619")
                        .param("lon", "19.9369")
                        .param("units", "imperial"))
                .andExpect(status().isOk());

        wireMock.verify(1, getRequestedFor(urlPathEqualTo(FORECAST_URL))
                .withQueryParam("temperature_unit", equalTo("fahrenheit")));
    }

    @Test
    void shouldReturn400WithoutCallingOpenMeteoWhenLatitudeIsInvalid() throws Exception {
        mockMvc.perform(get("/internal/weather")
                        .param("lat", "91")
                        .param("lon", "19.9369"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Latitude must be between -90 and 90"));

        // walidacja zatrzymała zapytanie, zanim poszło do Open-Meteo
        wireMock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldReturn502WhenOpenMeteoFails() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(FORECAST_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/internal/weather")
                        .param("lat", "50.0619")
                        .param("lon", "19.9369"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Unexpected error from weather API"));

        // 500 jest ponawiane - 3 próby = external-api.retry.max-attempts
        wireMock.verify(3, getRequestedFor(urlPathEqualTo(FORECAST_URL)));
    }

    // retry: pierwsza próba 503, druga się udaje
    @Test
    void shouldRetryAndReturnWeatherWhenOpenMeteoRecoversAfter503() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(FORECAST_URL)).inScenario("retry")
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("recovered"));
        wireMock.stubFor(WireMock.get(urlPathEqualTo(FORECAST_URL)).inScenario("retry")
                .whenScenarioStateIs("recovered")
                .willReturn(okJsonResponse("forecast/krakow.json")));

        mockMvc.perform(get("/internal/weather")
                        .param("lat", "50.0619")
                        .param("lon", "19.9369"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temp").value(18.4));

        wireMock.verify(2, getRequestedFor(urlPathEqualTo(FORECAST_URL)));
    }

    // cache: ta sama prognoza drugi raz obsłużona z pamięci, bez wołania Open-Meteo
    @Test
    void shouldServeRepeatedRequestFromCacheWithoutCallingOpenMeteoAgain() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(FORECAST_URL))
                .willReturn(okJsonResponse("forecast/krakow.json")));

        for (int request = 0; request < 2; request++) {
            mockMvc.perform(get("/internal/weather")
                            .param("lat", "50.0619")
                            .param("lon", "19.9369"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.temp").value(18.4));
        }

        wireMock.verify(1, getRequestedFor(urlPathEqualTo(FORECAST_URL)));
    }

    // odpowiedź 200 z treścią z pliku w __files
    private static ResponseDefinitionBuilder okJsonResponse(String bodyFile) {
        return aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBodyFile(bodyFile);
    }
}