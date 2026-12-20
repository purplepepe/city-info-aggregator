package com.maksles.cityinfo.weather.command;

import com.maksles.cityinfo.weather.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetWeatherCommandTest {

    // normalizacja: spacje i wielkość liter nie mają znaczenia
    @Test
    void shouldNormalizeUnits() {
        GetWeatherCommand command = new GetWeatherCommand(50.06, 19.94, " Imperial ");

        assertThat(command.units()).isEqualTo("imperial");
    }

    // wartości graniczne są poprawne
    @Test
    void shouldAcceptBoundaryCoordinates() {
        assertThatCode(() -> new GetWeatherCommand(-90, 180, "metric"))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-90.1, 90.1})
    void shouldThrowWhenLatitudeIsOutOfRange(double lat) {
        assertThatThrownBy(() -> new GetWeatherCommand(lat, 19.94, "metric"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Latitude must be between -90 and 90");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-180.1, 180.1})
    void shouldThrowWhenLongitudeIsOutOfRange(double lon) {
        assertThatThrownBy(() -> new GetWeatherCommand(50.06, lon, "metric"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Longitude must be between -180 and 180");
    }

    // null, pusty tekst i nieobsługiwana jednostka - ten sam błąd
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"kelvin"})
    void shouldThrowWhenUnitsAreNotSupported(String units) {
        assertThatThrownBy(() -> new GetWeatherCommand(50.06, 19.94, units))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Units must be metric or imperial");
    }
}