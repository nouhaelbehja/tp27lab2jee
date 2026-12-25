#!/usr/bin/env bash
# Usage : ./loadtest.sh BOOK_ID [REQUESTS] [DOSSIER_RESULTATS]
set -euo pipefail

BOOK_ID="${1:?Usage : ./loadtest.sh BOOK_ID [REQUESTS] [DOSSIER]}"
REQUESTS="${2:-50}"
OUT="${3:-$(mktemp -d)}"
PORTS=("${BOOK1_PORT:-8081}" "${BOOK2_PORT:-8083}" "${BOOK3_PORT:-8084}")

mkdir -p "$OUT/bodies"
rm -f "$OUT"/bodies/*.json "$OUT"/bodies/*.meta

echo "== Load test =="
echo "BookId=$BOOK_ID Requests=$REQUESTS Ports=${PORTS[*]}"

run_one() {
  local i="$1" port="${PORTS[$(($1 % 3))]}" meta
  meta="$(curl -s -m 60 -o "$OUT/bodies/$i.json" -w '%{http_code} %{time_total}' \
    -X POST "http://localhost:${port}/api/books/${BOOK_ID}/borrow" || true)"
  echo "$port ${meta:-000 0}" > "$OUT/bodies/$i.meta"
}

for i in $(seq 1 "$REQUESTS"); do run_one "$i" & done
wait

: > "$OUT/success.txt"; : > "$OUT/conflict.txt"; : > "$OUT/other.txt"; : > "$OUT/temps.txt"
for i in $(seq 1 "$REQUESTS"); do
  read -r port status temps < "$OUT/bodies/$i.meta"
  case "$status" in
    200) fichier=success.txt ;;
    409) fichier=conflict.txt ;;
    *)   fichier=other.txt ;;
  esac
  echo "$port $status $(cat "$OUT/bodies/$i.json" 2>/dev/null || true)" >> "$OUT/$fichier"
  echo "$temps" >> "$OUT/temps.txt"
done
rm -rf "$OUT/bodies"

compter() { grep -c "$1" "$2" || true; }

echo
echo "== Résultats =="
echo "Success (200):  $(wc -l < "$OUT/success.txt")"
echo "Conflict (409): $(wc -l < "$OUT/conflict.txt")"
echo "Other:          $(wc -l < "$OUT/other.txt")"
echo
echo "== Détails ajoutés =="
for port in "${PORTS[@]}"; do
  echo "Instance $port : $(compter "^$port " "$OUT/success.txt") succès"
done
echo "Prix réel      : $(compter '"priceSource":"PRICING_SERVICE"' "$OUT/success.txt")"
echo "Prix fallback  : $(compter '"priceSource":"FALLBACK"' "$OUT/success.txt")"
sort -n "$OUT/temps.txt" | awk '{t[NR]=$1; s+=$1}
  END {p=int(NR*0.95); if (p<NR*0.95) p++; printf "Temps moyen    : %.0f ms\nTemps p95      : %.0f ms\n", s/NR*1000, t[p]*1000}'
echo
echo "Fichiers détails : $OUT"
