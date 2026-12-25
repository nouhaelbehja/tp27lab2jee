package com.example.bookservice.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

/** Écrit une ligne de log à chaque changement d'état du circuit breaker. */
@Configuration
public class ResilienceLogs {

    private static final Logger log = LoggerFactory.getLogger(ResilienceLogs.class);

    private final CircuitBreakerRegistry registry;

    public ResilienceLogs(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    @PostConstruct
    void suivreLesTransitions() {
        registry.circuitBreaker("pricing").getEventPublisher()
                .onStateTransition(e -> log.info("Circuit breaker {} : {}",
                        e.getCircuitBreakerName(), e.getStateTransition()));
    }
}
