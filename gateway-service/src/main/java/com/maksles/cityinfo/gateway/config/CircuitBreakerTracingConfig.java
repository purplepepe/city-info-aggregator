package com.maksles.cityinfo.gateway.config;

import io.micrometer.context.ContextExecutorService;
import io.micrometer.context.ContextSnapshotFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;

@Configuration
public class CircuitBreakerTracingConfig {

    // circuit breaker wykonuje wywołania w osobnych wątkach, kopiujemy do nich kontekst śledzenia (traceId)
    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> tracingExecutorCustomizer() {
        ContextSnapshotFactory snapshotFactory = ContextSnapshotFactory.builder().build();
        return factory -> factory.configureExecutorService(
                ContextExecutorService.wrap(Executors.newCachedThreadPool(), snapshotFactory::captureAll));
    }
}