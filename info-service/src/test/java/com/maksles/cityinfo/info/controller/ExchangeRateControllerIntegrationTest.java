package com.maksles.cityinfo.info.controller;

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
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// test całej ścieżki: kontroler -> serwis -> klient Feign -> WireMock udający Frankfurter
@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(
        name = "frankfurter",
        filesUnderClasspath = "wiremock/frankfurter",
        baseUrlProperties = "spring.cloud.openfeign.client.config.frankfurter.url"))
class ExchangeRateControllerIntegrationTest {

    private static final String LATEST_URL = "/latest";

    @InjectWireMock("frankfurter")
    private WireMockServer wireMock;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void resetWireMock() {
        wireMock.resetAll();   // każdy test zaczyna z czystymi stubami i licznikiem zapytań
    }

    // waluta lokalna PLN, kursy tylko dla pozostałych walut z listy
    @Test
    void shouldReturnExchangeRatesForCountryCurrency() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(LATEST_URL))
                .withQueryParam("base", equalTo("PLN"))
                .withQueryParam("symbols", equalTo("EUR,USD"))
                .willReturn(jsonResponse(200, "latest/pln.json")));

        mockMvc.perform(get("/internal/fx").param("country", "pl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.localCurrency").value("PLN"))
                .andExpect(jsonPath("$.rates.EUR").value(0.2343))
                .andExpect(jsonPath("$.rates.USD").value(0.2758))
                .andExpect(jsonPath("$.source").value("Frankfurter"));
    }

    @Test
    void shouldReturn404WhenFrankfurterDoesNotSupportCurrency() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(LATEST_URL))
                .withQueryParam("base", equalTo("NGN"))
                .willReturn(jsonResponse(404, "latest/not-found.json")));

        mockMvc.perform(get("/internal/fx").param("country", "NG"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Exchange rates not available for currency: NGN"));
    }

    @Test
    void shouldReturn404WithoutCallingFrankfurterWhenCountryIsUnknown() throws Exception {
        mockMvc.perform(get("/internal/fx").param("country", "XX"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Currency not found for country: XX"));

        wireMock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldReturn400WithoutCallingFrankfurterWhenCountryIsInvalid() throws Exception {
        mockMvc.perform(get("/internal/fx").param("country", "POL"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Country must be a two-letter ISO code"));

        wireMock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void shouldReturn502WhenFrankfurterFails() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo(LATEST_URL))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/internal/fx").param("country", "PL"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Unexpected error from external API"));
    }

    // odpowiedź z podanym statusem i treścią z pliku w __files
    private static ResponseDefinitionBuilder jsonResponse(int status, String bodyFile) {
        return aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBodyFile(bodyFile);
    }
}