package com.maksles.cityinfo.gateway.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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

// test całej ścieżki gateway: trzy WireMocki udają serwisy wewnętrzne
@SpringBootTest
@AutoConfigureMockMvc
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

    @InjectWireMock("city-service")
    private WireMockServer cityService;

    @InjectWireMock("weather-service")
    private WireMockServer weatherService;

    @InjectWireMock("info-service")
    private WireMockServer infoService;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void resetWireMocks() {
        cityService.resetAll();
        weatherService.resetAll();
        infoService.resetAll();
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

    @Test
    void shouldReturn400WithoutCallingAnyServiceWhenUnitsAreInvalid() throws Exception {
        mockMvc.perform(get("/api/cities/{city}", "Kraków").param("units", "kelvin"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Units must be metric or imperial"));

        cityService.verify(0, anyRequestedFor(anyUrl()));
        weatherService.verify(0, anyRequestedFor(anyUrl()));
        infoService.verify(0, anyRequestedFor(anyUrl()));
    }

    // na razie awaria jednego serwisu = błąd całego zapytania; w etapie 5 zmienimy to na 206
    @Test
    void shouldReturn502WhenWeatherServiceFails() throws Exception {
        stubAllServicesForKrakow();
        weatherService.stubFor(WireMock.get(urlPathEqualTo(WEATHER_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/api/cities/{city}", "Kraków"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Unexpected error from internal service"));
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