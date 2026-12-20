package com.maksles.cityinfo.city.client;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

// konfiguracja tylko dla NominatimClient
// celowo bez @Configuration, inaczej ustawienia obejmą wszystkich klientów Feign
public class NominatimClientConfig {

    // każde zapytanie musi mieć User-Agent identyfikujący aplikację
    @Bean
    public RequestInterceptor nominatimUserAgentInterceptor(@Value("${nominatim.user-agent}") String userAgent) {
        return template -> template.header("User-Agent", userAgent);
    }
}
