package com.maksles.cityinfo.gateway.service;

import com.maksles.cityinfo.gateway.client.CityClient;
import com.maksles.cityinfo.gateway.client.CityResponseDto;
import com.maksles.cityinfo.gateway.client.ExchangeRatesResponseDto;
import com.maksles.cityinfo.gateway.client.InfoClient;
import com.maksles.cityinfo.gateway.client.InfoItemResponseDto;
import com.maksles.cityinfo.gateway.client.WeatherClient;
import com.maksles.cityinfo.gateway.client.WeatherResponseDto;
import com.maksles.cityinfo.gateway.command.GetCityInfoCommand;
import com.maksles.cityinfo.gateway.exception.CityNotFoundException;
import com.maksles.cityinfo.gateway.model.CityAggregate;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// test jednostkowy - bez Springa, wszystkie serwisy wewnętrzne zastąpione mockami
@ExtendWith(MockitoExtension.class)
class CityInfoServiceTest {

    // stały zegar - czas z milisekundami, żeby sprawdzić obcięcie do sekund
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-20T19:13:16.892Z"), ZoneOffset.UTC);
    private static final CityResponseDto KRAKOW = new CityResponseDto("Kraków", "PL", 50.06, 19.94);

    @Mock
    private CityClient cityClient;

    @Mock
    private WeatherClient weatherClient;

    @Mock
    private InfoClient infoClient;

    private CityInfoService cityInfoService;

    @BeforeEach
    void setUp() {
        cityInfoService = new CityInfoService(cityClient, weatherClient, infoClient, FIXED_CLOCK);
    }

    // współrzędne i kraj z city-service trafiają do kolejnych serwisów
    @Test
    void shouldAggregateDataFromAllServices() {
        WeatherResponseDto weather = new WeatherResponseDto(6.9, 4.7, "Cloudy", List.of());
        List<InfoItemResponseDto> info = List.of(new InfoItemResponseDto("Sukiennice", "Opis", "url", null));
        ExchangeRatesResponseDto fx = new ExchangeRatesResponseDto("PLN", Map.of("EUR", 0.2253), "Frankfurter");
        when(cityClient.findCity("Kraków", "pl")).thenReturn(KRAKOW);
        when(weatherClient.getWeather(50.06, 19.94, "metric")).thenReturn(weather);
        when(infoClient.getInfo(50.06, 19.94, "pl", 3)).thenReturn(info);
        when(infoClient.getExchangeRates("PL")).thenReturn(fx);

        CityAggregate result = cityInfoService.getCityInfo(new GetCityInfoCommand("Kraków", "pl", "metric"));

        assertThat(result.city()).isEqualTo(KRAKOW);
        assertThat(result.weather()).isEqualTo(weather);
        assertThat(result.info()).isEqualTo(info);
        assertThat(result.fx()).isEqualTo(fx);
        assertThat(result.meta().requestedAt()).isEqualTo(Instant.parse("2026-12-20T19:13:16Z"));
        assertThat(result.meta().sources()).containsExactly("Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter");
        assertThat(result.meta().degraded()).isFalse();
    }

    // bez miasta nie ma czego agregować - pozostałe serwisy nie są wołane
    @Test
    void shouldThrowCityNotFoundWithoutCallingOtherServicesWhenCityServiceReturns404() {
        when(cityClient.findCity("xyzqwe123", "pl")).thenThrow(FeignException.NotFound.class);

        assertThatThrownBy(() -> cityInfoService.getCityInfo(new GetCityInfoCommand("xyzqwe123", "pl", "metric")))
                .isInstanceOf(CityNotFoundException.class)
                .hasMessage("City not found: xyzqwe123");

        verifyNoInteractions(weatherClient, infoClient);
    }
}