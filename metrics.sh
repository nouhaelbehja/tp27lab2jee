#!/usr/bin/env bash
# Affiche les métriques Resilience4j des trois instances.
set -euo pipefail
PORTS=("${BOOK1_PORT:-8081}" "${BOOK2_PORT:-8083}" "${BOOK3_PORT:-8084}")

valeur() { # port, métrique, tag
  curl -s "http://localhost:$1/actuator/metrics/$2?tag=$3" \
    | sed -n 's/.*"value":\([0-9.E+-]*\).*/\1/p' | head -1
}

printf '%-38s' "Métrique"; printf '%10s' "${PORTS[@]}"; echo
ligne() { # libellé, métrique, tag
  printf '%-37s' "$1"
  for p in "${PORTS[@]}"; do v="$(valeur "$p" "$2" "$3")"; printf '%10s' "${v:--}"; done
  echo
}
for k in successful_without_retry successful_with_retry failed_with_retry failed_without_retry; do
  ligne "retry $k" resilience4j.retry.calls "kind:$k"
done
ligne "circuit appels en échec" resilience4j.circuitbreaker.calls "kind:failed"
ligne "circuit appels refusés" resilience4j.circuitbreaker.not.permitted.calls "kind:not_permitted"
for e in closed open half_open; do
  ligne "circuit état $e" resilience4j.circuitbreaker.state "state:$e"
done
