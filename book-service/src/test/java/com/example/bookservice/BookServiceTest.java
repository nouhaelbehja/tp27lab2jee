package com.example.bookservice;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.bookservice.domain.Book;
import com.example.bookservice.domain.Categorie;
import com.example.bookservice.domain.StockEpuiseException;
import com.example.bookservice.repo.BookRepository;
import com.example.bookservice.service.BookService;
import com.example.bookservice.service.BookService.BorrowResult;
import com.example.bookservice.service.PricingClient.PriceSource;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Un petit serveur HTTP remplace pricing-service : les pannes sont ainsi déterministes. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "resilience4j.retry.instances.pricing.waitDuration=10ms")
@ActiveProfiles("dev")
class BookServiceTest {

    private static final AtomicInteger appels = new AtomicInteger();
    private static final AtomicInteger echecsRestants = new AtomicInteger();
    private static HttpServer pricing;

    @Autowired private BookService service;
    @Autowired private BookRepository repo;
    @Autowired private CircuitBreakerRegistry breakers;
    @Autowired private TestRestTemplate http;

    @DynamicPropertySource
    static void demarrerPricing(DynamicPropertyRegistry registry) throws IOException {
        pricing = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        pricing.createContext("/api/prices/", exchange -> {
            appels.incrementAndGet();
            boolean echec = echecsRestants.getAndUpdate(n -> Math.max(0, n - 1)) > 0;
            byte[] corps = "75.0".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(echec ? 500 : 200, corps.length);
            exchange.getResponseBody().write(corps);
            exchange.close();
        });
        pricing.start();
        registry.add("pricing.base-url", () -> "http://127.0.0.1:" + pricing.getAddress().getPort());
    }

    @AfterAll
    static void arreterPricing() {
        pricing.stop(0);
    }

    @BeforeEach
    void reinitialiser() {
        repo.deleteAll();
        appels.set(0);
        echecsRestants.set(0);
        breakers.circuitBreaker("pricing").reset();
    }

    private Book livre(int stock) {
        return service.create(new Book("Dune", "Herbert", stock, "9782266320481", Categorie.ROMAN, 1965));
    }

    @Test
    void empruntNominal() {
        BorrowResult r = service.borrow(livre(2).getId());
        assertThat(r.stockLeft()).isEqualTo(1);
        assertThat(r.nombreEmprunts()).isEqualTo(1);
        assertThat(r.price()).isEqualTo(75.0);
        assertThat(r.priceSource()).isEqualTo(PriceSource.PRICING_SERVICE);
    }

    @Test
    void retryReussitALaTroisiemeTentative() {
        echecsRestants.set(2);
        BorrowResult r = service.borrow(livre(1).getId());
        assertThat(appels).hasValue(3);
        assertThat(r.priceSource()).isEqualTo(PriceSource.PRICING_SERVICE);
    }

    @Test
    void fallbackPuisOuvertureDuCircuit() {
        echecsRestants.set(Integer.MAX_VALUE);
        long id = livre(5).getId();
        BorrowResult premier = service.borrow(id);
        assertThat(premier.price()).isZero();
        assertThat(premier.priceSource()).isEqualTo(PriceSource.FALLBACK);
        service.borrow(id);
        assertThat(breakers.circuitBreaker("pricing").getState()).isEqualTo(CircuitBreaker.State.OPEN);

        int avant = appels.get();
        assertThat(service.borrow(id).priceSource()).isEqualTo(PriceSource.FALLBACK);
        assertThat(appels).as("circuit ouvert : pricing n'est plus appelé").hasValue(avant);
    }

    @Test
    void stockJamaisNegatifEnConcurrence() throws Exception {
        long id = livre(5).getId();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        Callable<Boolean> emprunt = () -> {
            try {
                service.borrow(id);
                return true;
            } catch (StockEpuiseException e) {
                return false;
            }
        };
        int succes = 0;
        for (Future<Boolean> f : pool.invokeAll(IntStream.range(0, 20).mapToObj(i -> emprunt).toList())) {
            succes += f.get() ? 1 : 0;
        }
        pool.shutdown();
        Book fin = repo.findById(id).orElseThrow();
        assertThat(succes).isEqualTo(5);
        assertThat(fin.getStock()).isZero();
        assertThat(fin.getNombreEmprunts()).isEqualTo(5);
    }

    @Test
    void codesHttp() {
        long id = livre(0).getId();
        ResponseEntity<String> epuise = http.postForEntity("/api/books/" + id + "/borrow", null, String.class);
        assertThat(epuise.getStatusCode().value()).isEqualTo(409);

        Book invalide = new Book("Sans ISBN", "X", 1, "123", Categorie.AUTRE, 2020);
        ResponseEntity<String> refus = http.postForEntity("/api/books", invalide, String.class);
        assertThat(refus.getStatusCode().value()).isEqualTo(400);
        assertThat(refus.getBody()).contains("isbn");
        assertThat(repo.count()).isEqualTo(1);
    }

    @Test
    void metriquesResilience4jExposees() {
        service.borrow(livre(1).getId());
        assertThat(http.getForObject("/actuator/metrics", String.class))
                .contains("resilience4j.retry.calls", "resilience4j.circuitbreaker.state");
    }
}
