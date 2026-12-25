# TP 27 — Test de charge et observabilité

Test de charge sur les trois instances de `book-service` du TP 26 : verrou DB, fallback Resilience4j et métriques Actuator.

## Ajouts

- Champs du livre : `isbn`, `categorie`, `anneePublication`, `langue`, `nombreEmprunts`, `dernierEmprunt`.
- Champs de l'emprunt : `devise`, `priceSource`, `borrowedAt`.
- `loadtest.sh` : succès par instance, prix réels et fallback, temps moyen et p95.
- `metrics.sh` : tableau des métriques retry et circuit breaker des trois instances.
- Log à chaque changement d'état du circuit breaker.

## Lancement

```bash
docker compose up -d --build
docker compose ps
```

Si un port est déjà utilisé, copier `.env.example` en `.env` et le modifier.

## 1. Concurrence

```bash
curl -X POST http://localhost:8081/api/books -H "Content-Type: application/json" \
  -d '{"title":"TP-Concurrency","author":"Demo","stock":10,"isbn":"9780000000001","categorie":"INFORMATIQUE","anneePublication":2026}'

./loadtest.sh BOOK_ID 50
curl http://localhost:8081/api/books
```

Sous Windows : `.\loadtest.ps1 -BookId BOOK_ID -Requests 50`.

Attendu : 10 succès (200), 40 conflits (409) et un stock final de 0.

## 2. Panne de pricing

```bash
docker compose stop pricing-service
curl -X POST http://localhost:8081/api/books -H "Content-Type: application/json" \
  -d '{"title":"TP-Fallback","author":"Demo","stock":10,"isbn":"9780000000002","categorie":"INFORMATIQUE","anneePublication":2026}'
./loadtest.sh ID_FALLBACK 30
```

Attendu : 10 succès avec `price` à `0.0` et `priceSource` à `FALLBACK`, 20 conflits.

## 3. Métriques

```bash
./metrics.sh
docker compose logs book-service-1 | grep "Circuit breaker"
docker compose start pricing-service
```

## Conclusion

Les trois instances sont trois JVM séparées : `synchronized` ne protège que l'une d'elles. Le verrou MySQL est commun à toutes, donc le stock ne devient jamais négatif.

Le circuit breaker cesse d'appeler `pricing-service` après trop d'échecs, ce qui évite d'attendre inutilement. Le fallback renvoie un prix de `0.0` et l'emprunt reste possible pendant la panne.
