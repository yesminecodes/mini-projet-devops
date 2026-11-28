#!/usr/bin/env bash
# Met en service une version PUBLIÉE (image tirée du registre, jamais reconstruite)
# puis vérifie la santé de l'application.
#
# Usage : ./scripts/deploy.sh v1.0.0
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION="${1:-}"; REQUESTED_VERSION="$VERSION"
if [[ ! "$VERSION" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "Usage : $0 vX.Y.Z   (ex. v1.0.0)" >&2
  exit 2
fi

# Charge .env (REGISTRY_IMAGE, mots de passe, APP_PORT...) sans écraser VERSION
if [ -f .env ]; then
  set -a; . ./.env; set +a
fi
VERSION="$REQUESTED_VERSION"; export VERSION
APP_PORT="${APP_PORT:-8080}"
STATE_FILE=".deployed_versions"

echo ">> Mise en service de ${VERSION} (${REGISTRY_IMAGE:-antigaspi})"
docker compose pull backend frontend
docker compose up -d --no-build

echo ">> Contrôle de santé sur http://localhost:${APP_PORT}/health"
for i in $(seq 1 60); do
  if curl -fs --max-time 3 "http://localhost:${APP_PORT}/health" | grep -q '"UP"'; then
    echo "${VERSION}" >> "$STATE_FILE"
    echo ">> OK : ${VERSION} est en service et en bonne santé."
    exit 0
  fi
  sleep 3
done

echo ">> ECHEC : /health ne répond pas après 3 minutes." >&2
docker compose ps >&2
docker compose logs --tail=50 backend >&2
echo ">> Pour revenir en arrière : ./scripts/rollback.sh" >&2
exit 1
