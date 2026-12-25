package com.example.bookservice.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class PricingClient {

    private static final Logger log = LoggerFactory.getLogger(PricingClient.class);

    private final RestTemplate rest;
    private final String baseUrl;

    public PricingClient(RestTemplate rest, @Value("${pricing.base-url}") String baseUrl) {
        this.rest = rest;
        this.baseUrl = baseUrl;
    }

    /**
     * Le fallback est porté par @Retry, l'aspect le plus externe. Placé sur @CircuitBreaker,
     * il transformerait le premier échec en succès et aucune nouvelle tentative n'aurait lieu.
     */
    @Retry(name = "pricing", fallbackMethod = "fallbackPrice")
    @CircuitBreaker(name = "pricing")
    public Price getPrice(long bookId) {
        Double price = rest.getForObject(baseUrl + "/api/prices/" + bookId, Double.class);
        return new Price(price == null ? 0.0 : price, PriceSource.PRICING_SERVICE);
    }

    /** Mêmes paramètres que getPrice, plus un Throwable. */
    Price fallbackPrice(long bookId, Throwable ex) {
        log.warn("Fallback pour le livre {} : {}", bookId, ex.toString());
        return new Price(0.0, PriceSource.FALLBACK);
    }

    public enum PriceSource { PRICING_SERVICE, FALLBACK }

    public record Price(double amount, PriceSource source) {
    }
}
