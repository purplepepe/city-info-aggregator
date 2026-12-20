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
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CityInfoService {

    private static final int INFO_LIMIT = 3;
    private static final String GEOCODING_SOURCE = "Nominatim";
    private static final String WEATHER_SOURCE = "Open-Meteo";
    private static final String INFO_SOURCE = "Wikipedia";

    private final CityClient cityClient;
    private final WeatherClient weatherClient;
    private final InfoClient infoClient;
    private final Clock clock;

    // najpierw miasto (potrzebne współrzędne i kraj), potem pozostałe serwisy
    public CityAggregate getCityInfo(GetCityInfoCommand command) {
        Instant requestedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        CityResponseDto city = findCityOrThrow(command);
        WeatherResponseDto weather = weatherClient.getWeather(city.lat(), city.lon(), command.units());
        List<InfoItemResponseDto> info = infoClient.getInfo(city.lat(), city.lon(), command.lang(), INFO_LIMIT);
        ExchangeRatesResponseDto fx = infoClient.getExchangeRates(city.country());
        List<String> sources = List.of(GEOCODING_SOURCE, WEATHER_SOURCE, INFO_SOURCE, fx.source());
        return new CityAggregate(city, weather, info, fx, new AggregateMeta(requestedAt, sources, false));
    }

    // 404 z city-service zamieniamy na własny wyjątek - bez miasta nie ma czego agregować
    private CityResponseDto findCityOrThrow(GetCityInfoCommand command) {
        try {
            return cityClient.findCity(command.city(), command.lang());
        } catch (FeignException.NotFound exception) {
            throw new CityNotFoundException(command.city());
        }
    }
}