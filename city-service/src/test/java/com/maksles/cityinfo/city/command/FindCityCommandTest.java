package com.maksles.cityinfo.city.command;

import com.maksles.cityinfo.city.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FindCityCommandTest {

    // normalizacja: spacje na początku i końcu są usuwane
    @Test
    void shouldTrimQueryAndLanguage() {
        FindCityCommand command = new FindCityCommand("  krakow  ", " pl ");

        assertThat(command.query()).isEqualTo("krakow");
        assertThat(command.lang()).isEqualTo("pl");
    }

    // null, pusty tekst i same spacje - ten sam błąd
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldThrowWhenQueryIsBlank(String query) {
        assertThatThrownBy(() -> new FindCityCommand(query, "pl"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("City query must not be blank");
    }

    @Test
    void shouldThrowWhenQueryIsTooLong() {
        String tooLongQuery = "a".repeat(101);

        assertThatThrownBy(() -> new FindCityCommand(tooLongQuery, "pl"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("City query must not be longer than 100 characters");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldThrowWhenLanguageIsBlank(String lang) {
        assertThatThrownBy(() -> new FindCityCommand("krakow", lang))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Language must not be blank");
    }
}
