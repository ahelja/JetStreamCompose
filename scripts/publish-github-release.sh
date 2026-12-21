#!/usr/bin/env bash
# Pubblica (o aggiorna) una GitHub Release con l'APK di JetStream Radio.
#
# Uso:
#   bash scripts/publish-github-release.sh <tag> [file.apk]
#
# Variabili:
#   PRERELEASE=true   crea la release come pre-release (default: false)
#   GH_TOKEN          token GitHub (nei workflow: secrets.GITHUB_TOKEN)
set -euo pipefail

TAG="${1:-}"
APK="${2:-dist/JetStreamRadio-armeabi-v7a-release.apk}"
PRERELEASE="${PRERELEASE:-false}"
ASSET_NAME="JetStreamRadio-armeabi-v7a-release.apk"

if [ -z "$TAG" ]; then
  echo "Uso: $0 <tag> [file.apk]" >&2
  exit 2
fi

if [ ! -f "$APK" ]; then
  echo "ERRORE: APK non trovato: $APK" >&2
  echo "Esegui prima 'make release'." >&2
  exit 2
fi

if ! command -v gh >/dev/null 2>&1; then
  echo "ERRORE: serve GitHub CLI (gh)." >&2
  exit 2
fi

commit="$(git rev-parse --short HEAD 2>/dev/null || printf 'unknown')"
notes="$(mktemp)"
trap 'rm -f "$notes"' EXIT

cat >"$notes" <<EOF
APK Android/TV di JetStream Radio.

- Build: release (firmata con la debug keystore del progetto, installabile via sideload)
- ABI: armeabi-v7a (compatibile con MiTV-AFKR0 "jaws")
- Commit: $commit

Al primo avvio l'app chiede l'URL del file M3U da usare come catalogo stazioni.
EOF

upload_arg="$APK#$ASSET_NAME"

if gh release view "$TAG" >/dev/null 2>&1; then
  echo "==> Aggiorno la release esistente: $TAG"
  gh release upload "$TAG" "$upload_arg" --clobber
else
  echo "==> Creo la release: $TAG"
  args=(--title "JetStream Radio $TAG" --notes-file "$notes")
  case "$PRERELEASE" in
    true|True|TRUE|1) args+=(--prerelease) ;;
  esac
  gh release create "$TAG" "$upload_arg" "${args[@]}"
fi

echo "==> Release pronta: $(gh release view "$TAG" --json url --jq .url)"
