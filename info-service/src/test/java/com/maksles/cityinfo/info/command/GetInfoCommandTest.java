package com.maksles.cityinfo.info.command;

import com.maksles.cityinfo.info.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetInfoCommandTest {

    // normalizacja: " PL " -> "pl"
    @Test
    void shouldNormalizeLanguage() {
        GetInfoCommand command = new GetInfoCommand(50.06, 19.94, " PL ", 3);

        assertThat(command.lang()).isEqualTo("pl");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-90.1, 90.1})
    void shouldThrowWhenLatitudeIsOutOfRange(double lat) {
        assertThatThrownBy(() -> new GetInfoCommand(lat, 19.94, "pl", 3))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Latitude must be between -90 and 90");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-180.1, 180.1})
    void shouldThrowWhenLongitudeIsOutOfRange(double lon) {
        assertThatThrownBy(() -> new GetInfoCommand(50.06, lon, "pl", 3))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Longitude must be between -180 and 180");
    }

    // język trafia do adresu serwera - "evil.com" nie może przejść walidacji
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"evil.com", "pol", "p1"})
    void shouldThrowWhenLanguageIsNotTwoLetterCode(String lang) {
        assertThatThrownBy(() -> new GetInfoCommand(50.06, 19.94, lang, 3))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Language must be a two-letter code");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 11})
    void shouldThrowWhenLimitIsOutOfRange(int limit) {
        assertThatThrownBy(() -> new GetInfoCommand(50.06, 19.94, "pl", limit))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Limit must be between 1 and 10");
    }
}