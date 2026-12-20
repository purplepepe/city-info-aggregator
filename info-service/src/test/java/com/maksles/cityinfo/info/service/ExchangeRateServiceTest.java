package com.maksles.cityinfo.info.service;

import com.maksles.cityinfo.info.client.FrankfurterClient;
import com.maksles.cityinfo.info.client.FrankfurterRatesDto;
import com.maksles.cityinfo.info.command.GetExchangeRatesCommand;
import com.maksles.cityinfo.info.exception.CurrencyNotFoundException;
import com.maksles.cityinfo.info.exception.UnsupportedCurrencyException;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// test jednostkowy - bez Springa, klient Frankfurtera zastąpiony mockiem
@ExtendWith(MockitoExtension.class)
class ExchangeRateServiceTest {

    @Mock
    private FrankfurterClient frankfurterClient;

    private ExchangeRateService exchangeRateService;

    // serwis tworzymy ręcznie, bo lista walut przychodzi z @Value
    @BeforeEach
    void setUp() {
        exchangeRateService = new ExchangeRateService(frankfurterClient, List.of("PLN", "EUR", "USD"));
    }

    // Polska -> PLN, przeliczamy na pozostałe waluty z listy
    @Test
    void shouldRequestRatesForLocalCurrencyWithoutItselfInSymbols() {
        FrankfurterRatesDto rates = new FrankfurterRatesDto("PLN", "2026-12-18", Map.of("EUR", 0.2343, "USD", 0.2758));
        when(frankfurterClient.getLatestRates("PLN", "EUR,USD")).thenReturn(rates);

        FrankfurterRatesDto result = exchangeRateService.getExchangeRates(new GetExchangeRatesCommand("PL"));

        assertThat(result).isEqualTo(rates);
    }

    // Niemcy -> EUR, wśród walut docelowych pojawia się PLN
    @Test
    void shouldIncludePlnWhenLocalCurrencyIsEuro() {
        FrankfurterRatesDto rates = new FrankfurterRatesDto("EUR", "2026-12-18", Map.of("PLN", 4.27, "USD", 1.16));
        when(frankfurterClient.getLatestRates("EUR", "PLN,USD")).thenReturn(rates);

        FrankfurterRatesDto result = exchangeRateService.getExchangeRates(new GetExchangeRatesCommand("DE"));

        assertThat(result).isEqualTo(rates);
    }

    // nieznany kraj - błąd jeszcze przed wywołaniem API
    @Test
    void shouldThrowCurrencyNotFoundWithoutCallingApiWhenCountryIsUnknown() {
        assertThatThrownBy(() -> exchangeRateService.getExchangeRates(new GetExchangeRatesCommand("XX")))
                .isInstanceOf(CurrencyNotFoundException.class)
                .hasMessage("Currency not found for country: XX");

        verifyNoInteractions(frankfurterClient);
    }

    // Frankfurter zwraca 404 dla walut spoza listy EBC
    @Test
    void shouldThrowUnsupportedCurrencyWhenFrankfurterReturns404() {
        when(frankfurterClient.getLatestRates("NGN", "PLN,EUR,USD")).thenThrow(FeignException.NotFound.class);

        assertThatThrownBy(() -> exchangeRateService.getExchangeRates(new GetExchangeRatesCommand("NG")))
                .isInstanceOf(UnsupportedCurrencyException.class)
                .hasMessage("Exchange rates not available for currency: NGN");
    }
}