#!/bin/bash
# Bundles real logos of the built-in tokens into the app (from the public Trust Wallet assets repo).
# A logo that cannot be downloaded is simply skipped: the app then draws the symbol instead.
set -u
OUT="native/app/src/main/assets/logos"; mkdir -p "$OUT"
BASE="https://raw.githubusercontent.com/trustwallet/assets/master/blockchains/tron"
get() { curl -fsSL -m 20 "$1" -o "$OUT/$2.png" && echo "ok  $2" || { rm -f "$OUT/$2.png"; echo "skip $2"; }; }
get "$BASE/info/logo.png" TRX
for c in TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t TPYmHEhy5n8TCEfYGqW2rPxsghSfzghPDn TEkxiTehnzSmSe2XqrBj4w32RUN966rdz8 \
         TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65 THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S \
         TCFLL5dx5ZJdKnWuesXxi1VPwjLVmWZZy9 TAFjULxiVgT4qWk6UZwjqwZXTSaGaqnVp4 TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7 \
         TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4 TNUC9Qb1rRpS5CbWLmNMxXBjyFoydXjWFR; do
  get "$BASE/assets/$c/logo.png" "$c"
done
# wrapped coins without a TRON logo: use the original coin's logo
[ -f "$OUT/TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65.png" ] || get "https://raw.githubusercontent.com/trustwallet/assets/master/blockchains/bitcoin/info/logo.png" TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65
[ -f "$OUT/THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF.png" ] || get "https://raw.githubusercontent.com/trustwallet/assets/master/blockchains/ethereum/info/logo.png" THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF
# keep only real PNG files
for f in "$OUT"/*.png; do [ -f "$f" ] || continue; head -c 8 "$f" | grep -q PNG || { echo "not png: $f"; rm -f "$f"; }; done
ls "$OUT" | wc -l
