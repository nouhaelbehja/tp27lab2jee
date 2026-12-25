package com.example.pricingservice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "pricing.failure-rate=0")
class PricingControllerTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void prixCalculeSelonLeLivre() {
        assertThat(http.getForObject("/api/prices/1", Double.class)).isEqualTo(55.0);
    }

    @Test
    void panneForcee() {
        assertThat(http.getForEntity("/api/prices/1?fail=true", String.class).getStatusCode().value())
                .isEqualTo(500);
    }

    @Test
    void sondeReadinessDisponible() {
        assertThat(http.getForObject("/actuator/health/readiness", String.class)).contains("UP");
    }
}
