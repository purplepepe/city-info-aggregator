package com.maksles.cityinfo.gateway.command;

import com.maksles.cityinfo.gateway.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetCityInfoCommandTest {

    // normalizacja: spacje wokół nazwy, małe litery w języku i jednostkach
    @Test
    void shouldNormalizeInput() {
        GetCityInfoCommand command = new GetCityInfoCommand("  Kraków  ", " PL ", " Metric ");

        assertThat(command.city()).isEqualTo("Kraków");
        assertThat(command.lang()).isEqualTo("pl");
        assertThat(command.units()).isEqualTo("metric");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldThrowWhenCityIsBlank(String city) {
        assertThatThrownBy(() -> new GetCityInfoCommand(city, "pl", "metric"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("City must not be blank");
    }

    @Test
    void shouldThrowWhenCityIsTooLong() {
        String tooLongCity = "a".repeat(101);

        assertThatThrownBy(() -> new GetCityInfoCommand(tooLongCity, "pl", "metric"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("City must not be longer than 100 characters");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"evil.com"})
    void shouldThrowWhenLanguageIsNotTwoLetterCode(String lang) {
        assertThatThrownBy(() -> new GetCityInfoCommand("Kraków", lang, "metric"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Language must be a two-letter code");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"kelvin"})
    void shouldThrowWhenUnitsAreNotSupported(String units) {
        assertThatThrownBy(() -> new GetCityInfoCommand("Kraków", "pl", units))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Units must be metric or imperial");
    }
}