package com.maksles.cityinfo.weather.mapper;

import com.maksles.cityinfo.weather.client.OpenMeteoForecastDto;
import com.maksles.cityinfo.weather.client.OpenMeteoHourlyDto;
import com.maksles.cityinfo.weather.dto.ForecastHourDto;
import com.maksles.cityinfo.weather.dto.WeatherDto;
import com.maksles.cityinfo.weather.model.WeatherCondition;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.IntStream;

// MapStruct sam wygeneruje implementację przy kompilacji
@Mapper(componentModel = "spring")
public interface WeatherMapper {

    @Mapping(source = "current.temperature", target = "temp")
    @Mapping(source = "current.apparentTemperature", target = "feelsLike")
    @Mapping(source = "current.weatherCode", target = "condition", qualifiedByName = "toCondition")
    @Mapping(source = "hourly", target = "forecastHours", qualifiedByName = "toForecastHours")
    WeatherDto toDto(OpenMeteoForecastDto forecast);

    // kod WMO -> czytelny opis, np. 3 -> "Cloudy"
    @Named("toCondition")
    default String toCondition(int weatherCode) {
        return WeatherCondition.fromCode(weatherCode).getLabel();
    }

    // łączymy dwie listy z Open-Meteo (godziny i temperatury) w jedną listę obiektów
    // czas przychodzi bez strefy, ale prosimy o GMT, więc traktujemy go jako UTC
    @Named("toForecastHours")
    default List<ForecastHourDto> toForecastHours(OpenMeteoHourlyDto hourly) {
        return IntStream.range(0, hourly.time().size())
                .mapToObj(index -> new ForecastHourDto(
                        LocalDateTime.parse(hourly.time().get(index)).toInstant(ZoneOffset.UTC),
                        hourly.temperature().get(index)))
                .toList();
    }
}