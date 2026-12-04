#!/usr/bin/env bash
# Verifica che un APK sia installabile sul MiTV-AFKR0 ("jaws"), che ha
# userspace Android a 32 bit (armeabi-v7a).
#
# Uso: verify-apk.sh <file.apk> [abi-attesa]
#
# Esce 0 se l'APK e' compatibile, 1 se contiene solo ABI sbagliate, 2 su errore d'uso.
set -euo pipefail

APK="${1:-}"
EXPECTED_ABI="${2:-armeabi-v7a}"

if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "Uso: $0 <file.apk> [abi-attesa]" >&2
  exit 2
fi

if ! command -v unzip >/dev/null 2>&1; then
  echo "ERRORE: serve 'unzip' per ispezionare l'APK." >&2
  exit 2
fi

echo "==> Controllo ABI native di: $APK"
echo "    dimensione: $(du -h "$APK" | awk '{print $1}')"

# Elenca le ABI presenti in lib/<abi>/... (con fallback per unzip senza -Z1)
if ! entries=$(unzip -Z1 "$APK" 2>/dev/null); then
  entries=$(unzip -l "$APK" | awk 'NR > 3 { print $4 }')
fi
abis=$(printf '%s\n' "$entries" | awk -F/ '$1 == "lib" && NF >= 3 && $2 != "" { print $2 }' | sort -u)

if [ -z "$abis" ]; then
  echo "    librerie native: NESSUNA"
  echo "OK: APK solo Java/Kotlin -> nessun vincolo ABI."
  echo "    Installabile su $EXPECTED_ABI (e su qualsiasi altra ABI)."
  exit 0
fi

echo "    librerie native:"
printf '%s\n' "$abis" | sed 's/^/      - /'

has_expected=0
other=""
for abi in $abis; do
  if [ "$abi" = "$EXPECTED_ABI" ]; then
    has_expected=1
  else
    other="$other $abi"
  fi
done
other=$(printf '%s' "$other" | sed 's/^ *//')

if [ "$has_expected" -eq 0 ]; then
  echo ""
  echo "ERRORE: l'APK non contiene librerie per '$EXPECTED_ABI'." >&2
  echo "ABI presenti: $(printf '%s' "$abis" | tr '\n' ' ')" >&2
  echo "" >&2
  echo "Il MiTV-AFKR0 (jaws) ha userspace Android a 32 bit: accetta solo" >&2
  echo "APK con lib/armeabi-v7a/... oppure APK senza librerie native." >&2
  echo "Con sole librerie arm64-v8a il package manager restituisce" >&2
  echo "INSTALL_FAILED_NO_MATCHING_ABIS (sulla TV: \"App not installed\")." >&2
  echo "" >&2
  echo "Cosa fare:" >&2
  echo "  1. Se la libreria non serve: rimuovila da jetstream/src/main/jniLibs/." >&2
  echo "  2. Se serve: compila/ottieni la .so a 32 bit e mettila in" >&2
  echo "     jetstream/src/main/jniLibs/armeabi-v7a/ (stesso nome file)." >&2
  exit 1
fi

if [ -n "$other" ]; then
  echo "ATTENZIONE: presenti anche ABI extra ($other); su jaws verra' usata $EXPECTED_ABI."
fi

echo "OK: APK compatibile con $EXPECTED_ABI."
