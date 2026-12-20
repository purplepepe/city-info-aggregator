package com.maksles.cityinfo.info.command;

import com.maksles.cityinfo.info.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetExchangeRatesCommandTest {

    // normalizacja: " pl " -> "PL"
    @Test
    void shouldNormalizeCountryCode() {
        GetExchangeRatesCommand command = new GetExchangeRatesCommand(" pl ");

        assertThat(command.country()).isEqualTo("PL");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"POL", "P1", "p"})
    void shouldThrowWhenCountryIsNotTwoLetterCode(String country) {
        assertThatThrownBy(() -> new GetExchangeRatesCommand(country))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Country must be a two-letter ISO code");
    }
}