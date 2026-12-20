package com.maksles.cityinfo.city.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// ustawienia limitu zapytań do Nominatim wczytywane z application.properties (nominatim.rate-limit.*)
@ConfigurationProperties(prefix = "nominatim.rate-limit")
public record NominatimRateLimitProperties(int limitForPeriod, Duration refreshPeriod, Duration timeout) {
}