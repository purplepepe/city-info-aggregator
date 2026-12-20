package com.maksles.cityinfo.weather.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherConditionTest {

    // po jednym kodzie z każdej grupy + kod spoza listy
    @ParameterizedTest
    @CsvSource({
            "0, CLEAR",
            "2, PARTLY_CLOUDY",
            "3, CLOUDY",
            "45, FOG",
            "53, DRIZZLE",
            "63, RAIN",
            "81, RAIN",
            "75, SNOW",
            "95, THUNDERSTORM",
            "42, UNKNOWN"
    })
    void shouldMapWmoCodeToCondition(int code, WeatherCondition expected) {
        assertThat(WeatherCondition.fromCode(code)).isEqualTo(expected);
    }
}