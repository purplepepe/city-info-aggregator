package com.maksles.cityinfo.city.client;

import com.maksles.cityinfo.city.config.NominatimRateLimitProperties;
import feign.RequestInterceptor;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

// konfiguracja tylko dla NominatimClient
// celowo bez @Configuration, inaczej ustawienia obejmą wszystkich klientów Feign
public class NominatimClientConfig {

    // zasady Nominatim: każde zapytanie musi mieć User-Agent identyfikujący aplikację
    @Bean
    public RequestInterceptor nominatimUserAgentInterceptor(@Value("${nominatim.user-agent}") String userAgent) {
        return template -> template.header("User-Agent", userAgent);
    }

    // zasady Nominatim: maksymalnie 1 zapytanie na sekundę - pilnujemy tego sami, zanim dostaniemy 429
    // każde zapytanie czeka na wolne miejsce
    // jeśli nie dostanie go w czasie timeout -> RequestNotPermitted
    @Bean
    public RequestInterceptor nominatimRateLimitInterceptor(NominatimRateLimitProperties properties) {
        // Nominatim pozwala na maksymalnie 1 zapytanie na sekundę
        RateLimiterConfig config = RateLimiterConfig.custom()
                .limitForPeriod(properties.limitForPeriod())
                .limitRefreshPeriod(properties.refreshPeriod())
                .timeoutDuration(properties.timeout())
                .build();
        RateLimiter rateLimiter = RateLimiter.of("nominatim", config);
        // czeka na pozwolenie, a gdy minie timeout rzuca RequestNotPermitted (obsłużone jako 429)
        return template -> RateLimiter.waitForPermission(rateLimiter);
    }
}