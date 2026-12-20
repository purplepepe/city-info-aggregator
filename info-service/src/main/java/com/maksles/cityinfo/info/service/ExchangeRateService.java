package com.maksles.cityinfo.info.service;

import com.maksles.cityinfo.info.client.FrankfurterClient;
import com.maksles.cityinfo.info.client.FrankfurterRatesDto;
import com.maksles.cityinfo.info.command.GetExchangeRatesCommand;
import com.maksles.cityinfo.info.exception.CurrencyNotFoundException;
import com.maksles.cityinfo.info.exception.UnsupportedCurrencyException;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class ExchangeRateService {

    private final FrankfurterClient frankfurterClient;
    private final List<String> targetCurrencies;

    // konstruktor ręcznie, bo @Value nie przechodzi przez @RequiredArgsConstructor z Lomboka
    public ExchangeRateService(FrankfurterClient frankfurterClient,
                               @Value("${fx.target-currencies}") List<String> targetCurrencies) {
        this.frankfurterClient = frankfurterClient;
        this.targetCurrencies = targetCurrencies;
    }

    // cache: klucz to kod rodzaju, wyjątki nie trafiają do cache
    @Cacheable(cacheNames = "exchange-rates", key = "#command.country()")
    public FrankfurterRatesDto getExchangeRates(GetExchangeRatesCommand command) {
        String localCurrency = findCurrencyCodeOrThrow(command.country());
        try {
            return frankfurterClient.getLatestRates(localCurrency, toSymbols(localCurrency));
        } catch (FeignException.NotFound exception) {
            // Frankfurter obsługuje ok. 30 walut, dla pozostałych zwraca 404
            throw new UnsupportedCurrencyException(localCurrency);
        }
    }

    // kod kraju ISO -> kod waluty, np. "PL" -> "PLN" (wbudowane w Javę, bez dodatkowego API)
    private String findCurrencyCodeOrThrow(String country) {
        try {
            Currency currency = Currency.getInstance(Locale.of("", country));
            if (currency == null) {
                throw new CurrencyNotFoundException(country);
            }
            return currency.getCurrencyCode();
        } catch (IllegalArgumentException exception) {
            // Java nie zna takiego kodu kraju, np. "XX"
            throw new CurrencyNotFoundException(country);
        }
    }

    // waluty docelowe bez waluty lokalnej, np. dla PLN -> "EUR,USD"
    private String toSymbols(String localCurrency) {
        return targetCurrencies.stream()
                .filter(currency -> !currency.equals(localCurrency))
                .collect(Collectors.joining(","));
    }
}