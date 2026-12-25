package com.example.pricingservice.web;

import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prices")
public class PricingController {

    private final int failureRate;

    public PricingController(@Value("${pricing.failure-rate}") int failureRate) {
        this.failureRate = failureRate;
    }

    @GetMapping("/{bookId}")
    public double price(@PathVariable long bookId,
                        @RequestParam(name = "fail", defaultValue = "false") boolean fail) {
        if (fail) {
            throw new IllegalStateException("Pricing down (forced)");
        }
        if (ThreadLocalRandom.current().nextInt(100) < failureRate) {
            throw new IllegalStateException("Random failure");
        }
        return 50.0 + (bookId % 10) * 5.0;
    }
}
