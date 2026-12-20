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
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// test jednostkowy - bez Springa, serwisy wewnętrzne i circuit breaker zastąpione mockami
@ExtendWith(MockitoExtension.class)
class CityInfoServiceTest {

    // stały zegar - czas z milisekundami, żeby sprawdzić obcięcie do sekund
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-20T19:13:16.892Z"), ZoneOffset.UTC);
    private static final CityResponseDto KRAKOW = new CityResponseDto("Kraków", "PL", 50.06, 19.94);
    private static final WeatherResponseDto WEATHER = new WeatherResponseDto(6.9, 4.7, "Cloudy", List.of());
    private static final List<InfoItemResponseDto> INFO = List.of(new InfoItemResponseDto("Sukiennice", "Opis", "url", null));
    private static final ExchangeRatesResponseDto FX = new ExchangeRatesResponseDto("PLN", Map.of("EUR", 0.2253), "Frankfurter");

    @Mock
    private CityClient cityClient;

    @Mock
    private WeatherClient weatherClient;

    @Mock
    private InfoClient infoClient;

    @Mock
    private CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    private CityInfoService cityInfoService;

    @BeforeEach
    void setUp() {
        // lenient - w teście "city not found" obwody nie są w ogóle tworzone
        lenient().when(circuitBreakerFactory.create(anyString())).thenReturn(new PassThroughCircuitBreaker());
        cityInfoService = new CityInfoService(cityClient, weatherClient, infoClient, circuitBreakerFactory, FIXED_CLOCK);
    }

    // współrzędne i kraj z city-service trafiają do kolejnych serwisów
    @Test
    void shouldAggregateDataFromAllServices() {
        stubAllServicesForKrakow();

        CityAggregate result = cityInfoService.getCityInfo(new GetCityInfoCommand("Kraków", "pl", "metric"));

        assertThat(result.city()).isEqualTo(KRAKOW);
        assertThat(result.weather()).isEqualTo(WEATHER);
        assertThat(result.info()).isEqualTo(INFO);
        assertThat(result.fx()).isEqualTo(FX);
        assertThat(result.meta().requestedAt()).isEqualTo(Instant.parse("2026-12-20T19:13:16Z"));
        assertThat(result.meta().sources()).containsExactly("Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter");
        assertThat(result.meta().degraded()).isFalse();
    }

    // fallback: brak pogody nie przerywa odpowiedzi, tylko oznacza ją jako niepełną
    @Test
    void shouldReturnPartialResultWithoutWeatherWhenWeatherServiceFails() {
        stubAllServicesForKrakow();
        when(weatherClient.getWeather(50.06, 19.94, "metric")).thenThrow(FeignException.InternalServerError.class);

        CityAggregate result = cityInfoService.getCityInfo(new GetCityInfoCommand("Kraków", "pl", "metric"));

        assertThat(result.weather()).isNull();
        assertThat(result.info()).isEqualTo(INFO);
        assertThat(result.fx()).isEqualTo(FX);
        assertThat(result.meta().sources()).containsExactly("Nominatim", "Wikipedia", "Frankfurter");
        assertThat(result.meta().degraded()).isTrue();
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

    private void stubAllServicesForKrakow() {
        when(cityClient.findCity("Kraków", "pl")).thenReturn(KRAKOW);
        when(weatherClient.getWeather(50.06, 19.94, "metric")).thenReturn(WEATHER);
        when(infoClient.getInfo(50.06, 19.94, "pl", 3)).thenReturn(INFO);
        when(infoClient.getExchangeRates("PL")).thenReturn(FX);
    }

    // prosty obwód do testów: zawsze wykonuje wywołanie, a przy błędzie oddaje wynik fallbacku
    private static class PassThroughCircuitBreaker implements CircuitBreaker {

        @Override
        public <T> T run(Supplier<T> toRun, Function<Throwable, T> fallback) {
            try {
                return toRun.get();
            } catch (RuntimeException exception) {
                return fallback.apply(exception);
            }
        }
    }
}