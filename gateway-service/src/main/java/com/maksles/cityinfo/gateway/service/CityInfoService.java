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
import com.maksles.cityinfo.gateway.model.AggregateMeta;
import com.maksles.cityinfo.gateway.model.CityAggregate;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class CityInfoService {

    private static final int INFO_LIMIT = 3;
    private static final String GEOCODING_SOURCE = "Nominatim";
    private static final String WEATHER_SOURCE = "Open-Meteo";
    private static final String INFO_SOURCE = "Wikipedia";
    // osobny obwód dla każdego wywołania - awaria kursów walut nie blokuje ciekawostek
    private static final String WEATHER_CIRCUIT_BREAKER = "weather";
    private static final String INFO_CIRCUIT_BREAKER = "info";
    private static final String FX_CIRCUIT_BREAKER = "fx";

    private final CityClient cityClient;
    private final WeatherClient weatherClient;
    private final InfoClient infoClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final Clock clock;

    // miasto jest wymagane, pogoda, ciekawostki i kursy są opcjonalne - ich brak daje odpowiedź częściową
    public CityAggregate getCityInfo(GetCityInfoCommand command) {
        Instant requestedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        CityResponseDto city = findCityOrThrow(command);
        Optional<WeatherResponseDto> weather = callWithFallback(WEATHER_CIRCUIT_BREAKER,
                () -> weatherClient.getWeather(city.lat(), city.lon(), command.units()));
        Optional<List<InfoItemResponseDto>> info = callWithFallback(INFO_CIRCUIT_BREAKER,
                () -> infoClient.getInfo(city.lat(), city.lon(), command.lang(), INFO_LIMIT));
        Optional<ExchangeRatesResponseDto> fx = callWithFallback(FX_CIRCUIT_BREAKER,
                () -> infoClient.getExchangeRates(city.country()));

        // w źródłach tylko te serwisy, które odpowiedziały
        List<String> sources = new ArrayList<>(List.of(GEOCODING_SOURCE));
        weather.ifPresent(value -> sources.add(WEATHER_SOURCE));
        info.ifPresent(value -> sources.add(INFO_SOURCE));
        fx.ifPresent(value -> sources.add(value.source()));
        boolean degraded = weather.isEmpty() || info.isEmpty() || fx.isEmpty();

        return new CityAggregate(city, weather.orElse(null), info.orElse(null), fx.orElse(null),
                new AggregateMeta(requestedAt, sources, degraded));
    }

    // 404 z city-service zamieniamy na własny wyjątek - bez miasta nie ma czego agregować
    private CityResponseDto findCityOrThrow(GetCityInfoCommand command) {
        try {
            return cityClient.findCity(command.city(), command.lang());
        } catch (FeignException.NotFound exception) {
            throw new CityNotFoundException(command.city());
        }
    }

    // circuit breaker: błąd serwisu albo otwarty obwód -> fallback, czyli pusty Optional zamiast wyjątku
    private <T> Optional<T> callWithFallback(String circuitBreakerName, Supplier<T> call) {
        return circuitBreakerFactory.create(circuitBreakerName).run(
                () -> Optional.of(call.get()),
                throwable -> {
                    log.warn("Call to {} failed, returning partial response: {}", circuitBreakerName, throwable.toString());
                    return Optional.empty();
                });
    }
}