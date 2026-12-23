package com.maksles.cityinfo.weather.config;

import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// wszystkie klienty Feign w tym serwisie wołają zewnętrzne API,
// dlatego celowo jest tu @Configuration bo ustawienia obejmą każdego klienta
@Configuration
public class FeignRetryConfig {

    // decyduje, które błędy są ponawiane
    @Bean
    public ErrorDecoder externalApiErrorDecoder() {
        return new ExternalApiErrorDecoder();
    }

    // decyduje, jak ponawiać: odstęp rośnie 1,5 raza przy każdej próbie (backoff), maksymalnie do max-period
    @Bean
    public Retryer externalApiRetryer(@Value("${external-api.retry.period}") long period,
                                      @Value("${external-api.retry.max-period}") long maxPeriod,
                                      @Value("${external-api.retry.max-attempts}") int maxAttempts) {
        return new Retryer.Default(period, maxPeriod, maxAttempts);
    }
}