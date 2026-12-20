package com.maksles.cityinfo.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    // zegar jako bean zamiast Instant.now() - w testach podstawimy stały czas
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}