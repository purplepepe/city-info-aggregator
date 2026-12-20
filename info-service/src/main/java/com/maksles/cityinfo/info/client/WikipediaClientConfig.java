package com.maksles.cityinfo.info.client;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

// konfiguracja tylko dla WikipediaClient
// celowo bez @Configuration, inaczej ustawienia obejmą wszystkich klientów Feign
public class WikipediaClientConfig {

    // zasady Wikimedia: każde zapytanie musi mieć User-Agent identyfikujący aplikację
    @Bean
    public RequestInterceptor wikipediaUserAgentInterceptor(@Value("${wikipedia.user-agent}") String userAgent) {
        return template -> template.header("User-Agent", userAgent);
    }
}