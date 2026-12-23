package com.maksles.cityinfo.gateway.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;

// test całej ścieżki gateway: trzy WireMocki udają serwisy wewnętrzne, circuit breaker działa naprawdę
@SpringBootTest
@AutoConfigureMockMvc
// w testach Spring Boot domyślnie wyłącza tracing. Włączamy go by sprawdzić propagację traceId
@AutoConfigureObservability
@EnableWireMock({
        @ConfigureWireMock(
                name = "city-service",
                filesUnderClasspath = "wiremock/city-service",
                baseUrlProperties = "spring.cloud.openfeign.client.config.city-service.url"),
        @ConfigureWireMock(
                name = "weather-service",
                filesUnderClasspath = "wiremock/weather-service",
                baseUrlProperties = "spring.cloud.openfeign.client.config.weather-service.url"),
        @ConfigureWireMock(
                name = "info-service",
                filesUnderClasspath = "wiremock/info-service",
                baseUrlProperties = "spring.cloud.openfeign.client.config.info-service.url")
})
class CityInfoControllerIntegrationTest {

    private static final String CITY_URL = "/internal/city";
    private static final String WEATHER_URL = "/internal/weather";
    private static final String INFO_URL = "/internal/info";
    private static final String FX_URL = "/internal/fx";
    private static final String TRACEPARENT_PATTERN = "00-[0-9a-f]{32}-[0-9a-f]{16}-0[01]";

    @InjectWireMock("city-service")
    private WireMockServer cityService;

    @InjectWireMock("weather-service")
    private WireMockServer weatherService;

    @InjectWireMock("info-service")
    private WireMockServer infoService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void setUp() {
        cityService.resetAll();
        weatherService.resetAll();
        infoService.resetAll();
        // obwody pamiętają błędy z poprzednich testów - każdy test zaczyna z zamkniętymi obwodami
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    @Test
    void shouldReturnAggregatedCityInfoWhenAllServicesRespond() throws Exception {
        stubAllServicesForKrakow();

        mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city.name").value("Kraków"))
                .andExpect(jsonPath("$.city.country").value("PL"))
                .andExpect(jsonPath("$.weather.temp").value(6.9))
                .andExpect(jsonPath("$.weather.condition").value("Cloudy"))
                .andExpect(jsonPath("$.weather.forecastHours", hasSize(2)))
                .andExpect(jsonPath("$.info", hasSize(2)))
                .andExpect(jsonPath("$.info[0].title").value("Sukiennice w Krakowie"))
                .andExpect(jsonPath("$.fx.localCurrency").value("PLN"))
                .andExpect(jsonPath("$.fx.rates.EUR").value(0.2253))
                .andExpect(jsonPath("$.meta.requestedAt").exists())
                .andExpect(jsonPath("$.meta.sources", contains("Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter")))
                .andExpect(jsonPath("$.meta.degraded").value(false));

        // współrzędne i kraj z city-service przekazane dalej, domyślne lang=pl i units=metric
        weatherService.verify(1, getRequestedFor(urlPathEqualTo(WEATHER_URL))
                .withQueryParam("lat", equalTo("50.0619474"))
                .withQueryParam("lon", equalTo("19.9368564"))
                .withQueryParam("units", equalTo("metric")));
        infoService.verify(1, getRequestedFor(urlPathEqualTo(INFO_URL))
                .withQueryParam("lang", equalTo("pl"))
                .withQueryParam("limit", equalTo("3")));
        infoService.verify(1, getRequestedFor(urlPathEqualTo(FX_URL))
                .withQueryParam("country", equalTo("PL")));
    }

    // fallback: brak pogody -> 206, reszta danych jest, pogody nie ma w odpowiedzi
    @Test
    void shouldReturnPartialContentWithoutWeatherWhenWeatherServiceFails() throws Exception {
        stubAllServicesForKrakow();
        weatherService.stubFor(WireMock.get(urlPathEqualTo(WEATHER_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                .andExpect(status().isPartialContent())
                .andExpect(jsonPath("$.city.name").value("Kraków"))
                .andExpect(jsonPath("$.weather").doesNotExist())
                .andExpect(jsonPath("$.info", hasSize(2)))
                .andExpect(jsonPath("$.fx.localCurrency").value("PLN"))
                .andExpect(jsonPath("$.meta.sources", contains("Nominatim", "Wikipedia", "Frankfurter")))
                .andExpect(jsonPath("$.meta.degraded").value(true));
    }

    // przykład z treści zadania: info-service padł -> zwracamy pogodę i meta z informacją o degradacji
    @Test
    void shouldReturnPartialContentWithoutInfoAndFxWhenInfoServiceFails() throws Exception {
        stubAllServicesForKrakow();
        infoService.stubFor(WireMock.get(urlPathEqualTo(INFO_URL))
                .willReturn(aResponse().withStatus(503)));
        infoService.stubFor(WireMock.get(urlPathEqualTo(FX_URL))
                .willReturn(aResponse().withStatus(503)));

        mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                .andExpect(status().isPartialContent())
                .andExpect(jsonPath("$.weather.temp").value(6.9))
                .andExpect(jsonPath("$.info").doesNotExist())
                .andExpect(jsonPath("$.fx").doesNotExist())
                .andExpect(jsonPath("$.meta.sources", contains("Nominatim", "Open-Meteo")))
                .andExpect(jsonPath("$.meta.degraded").value(true));
    }

    // circuit breaker: po 5 błędach (minimum-number-of-calls) obwód się otwiera
    // i kolejne zapytania w ogóle nie trafiają do weather-service - od razu fallback
    @Test
    void shouldStopCallingWeatherServiceWhenCircuitBreakerOpens() throws Exception {
        stubAllServicesForKrakow();
        weatherService.stubFor(WireMock.get(urlPathEqualTo(WEATHER_URL))
                .willReturn(aResponse().withStatus(500)));

        for (int request = 0; request < 6; request++) {
            mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                    .andExpect(status().isPartialContent());
        }

        // 6 zapytań do gateway, ale tylko 5 dotarło do weather-service
        weatherService.verify(5, getRequestedFor(urlPathEqualTo(WEATHER_URL)));
    }

    @Test
    void shouldReturn404WithoutCallingOtherServicesWhenCityIsNotFound() throws Exception {
        cityService.stubFor(WireMock.get(urlPathEqualTo(CITY_URL))
                .willReturn(jsonResponse(404, "city/not-found.json")));

        mockMvc.perform(get("/api/cities/{city}", "xyzqwe123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("City not found: xyzqwe123"));

        weatherService.verify(0, anyRequestedFor(anyUrl()));
        infoService.verify(0, anyRequestedFor(anyUrl()));
    }

    // bez miasta nie ma odpowiedzi częściowej - 502
    @Test
    void shouldReturn502WhenCityServiceFails() throws Exception {
        cityService.stubFor(WireMock.get(urlPathEqualTo(CITY_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("City service is unavailable"));

        weatherService.verify(0, anyRequestedFor(anyUrl()));
        infoService.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldReturn400WithoutCallingAnyServiceWhenUnitsAreInvalid() throws Exception {
        mockMvc.perform(get("/api/cities/{city}", "Kraków").param("units", "kelvin"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Units must be metric or imperial"));

        cityService.verify(0, anyRequestedFor(anyUrl()));
        weatherService.verify(0, anyRequestedFor(anyUrl()));
        infoService.verify(0, anyRequestedFor(anyUrl()));
    }

    // tracing: każde wywołanie serwisu wewnętrznego (także z wątków circuit breakera) niesie nagłówek traceparent
    @Test
    void shouldPropagateTraceContextToAllInternalServices() throws Exception {
        stubAllServicesForKrakow();

        mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                .andExpect(status().isOk());

        cityService.verify(getRequestedFor(urlPathEqualTo(CITY_URL))
                .withHeader("traceparent", matching(TRACEPARENT_PATTERN)));
        weatherService.verify(getRequestedFor(urlPathEqualTo(WEATHER_URL))
                .withHeader("traceparent", matching(TRACEPARENT_PATTERN)));
        infoService.verify(getRequestedFor(urlPathEqualTo(INFO_URL))
                .withHeader("traceparent", matching(TRACEPARENT_PATTERN)));
        infoService.verify(getRequestedFor(urlPathEqualTo(FX_URL))
                .withHeader("traceparent", matching(TRACEPARENT_PATTERN)));
    }

    // happy path: wszystkie serwisy odpowiadają danymi dla Krakowa
    private void stubAllServicesForKrakow() {
        cityService.stubFor(WireMock.get(urlPathEqualTo(CITY_URL))
                .withQueryParam("query", equalTo("Kraków"))
                .willReturn(jsonResponse(200, "city/krakow.json")));
        weatherService.stubFor(WireMock.get(urlPathEqualTo(WEATHER_URL))
                .willReturn(jsonResponse(200, "weather/krakow.json")));
        infoService.stubFor(WireMock.get(urlPathEqualTo(INFO_URL))
                .willReturn(jsonResponse(200, "info/krakow.json")));
        infoService.stubFor(WireMock.get(urlPathEqualTo(FX_URL))
                .willReturn(jsonResponse(200, "fx/pln.json")));
    }

    // odpowiedź z podanym statusem i treścią z pliku w __files
    private static ResponseDefinitionBuilder jsonResponse(int status, String bodyFile) {
        return aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBodyFile(bodyFile);
    }
}