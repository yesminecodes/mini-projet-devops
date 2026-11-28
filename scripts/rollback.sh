#!/usr/bin/env bash
# Retour arrière : remet en service la version précédente.
#
# Usage :
#   ./scripts/rollback.sh            # revient à la dernière version différente de l'actuelle
#   ./scripts/rollback.sh v1.0.0     # revient à une version précise
set -euo pipefail
cd "$(dirname "$0")/.."

STATE_FILE=".deployed_versions"
TARGET="${1:-}"

if [ -z "$TARGET" ]; then
  [ -s "$STATE_FILE" ] || { echo "Aucun historique de déploiement ($STATE_FILE)." >&2; exit 1; }
  CURRENT="$(tail -n 1 "$STATE_FILE")"
  TARGET="$(grep -v "^${CURRENT}$" "$STATE_FILE" | tail -n 1 || true)"
  [ -n "$TARGET" ] || { echo "Aucune version précédente trouvée." >&2; exit 1; }
  echo ">> Version actuelle : ${CURRENT} -> retour à ${TARGET}"
fi

exec ./scripts/deploy.sh "$TARGET"
