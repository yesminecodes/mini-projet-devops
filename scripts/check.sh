#!/usr/bin/env bash
# Script de contrôle : renvoie 0 si tout est conforme, un code non nul sinon.
#
# Usage :
#   ./scripts/check.sh                       # contrôles statiques
#   ./scripts/check.sh --tests               # + tests Maven du backend
#   ./scripts/check.sh --health http://localhost:8080   # + appel de /health
set -u
cd "$(dirname "$0")/.."

ERRORS=0
ok()   { echo "  [OK]    $1"; }
fail() { echo "  [ECHEC] $1"; ERRORS=$((ERRORS + 1)); }

RUN_TESTS=0
HEALTH_URL=""
while [ $# -gt 0 ]; do
  case "$1" in
    --tests)  RUN_TESTS=1 ;;
    --health) shift; HEALTH_URL="${1:-}" ;;
    *) echo "Option inconnue : $1"; exit 2 ;;
  esac
  shift
done

echo "== 1. Fichiers obligatoires =="
for f in \
  docker-compose.yml .env.example .gitignore README.md .github/workflows/ci.yml .github/workflows/release.yml \
  antigaspi-backend/Dockerfile antigaspi-backend/.dockerignore \
  antigaspi-client/Dockerfile antigaspi-client/.dockerignore \
  scripts/deploy.sh scripts/rollback.sh; do
  if [ -f "$f" ]; then ok "$f"; else fail "$f est manquant"; fi
done

echo "== 2. Bonnes pratiques des Dockerfile =="
for d in antigaspi-backend antigaspi-client; do
  grep -q '^HEALTHCHECK' "$d/Dockerfile" && ok "$d : HEALTHCHECK" || fail "$d : HEALTHCHECK absent"
  if grep -Eq '^FROM .*:latest|^FROM [^: ]+( |$)' "$d/Dockerfile"; then
    fail "$d : tag d'image implicite ou :latest"
  else
    ok "$d : tags explicites"
  fi
done
grep -q '^USER ' antigaspi-backend/Dockerfile && ok "backend : utilisateur non root" || fail "backend : pas de USER"
# nginx-unprivileged tourne déjà sans root
grep -q 'nginx-unprivileged' antigaspi-client/Dockerfile && ok "frontend : nginx non root" || fail "frontend : image nginx non root attendue"

echo "== 3. Compose =="
if docker compose version >/dev/null 2>&1; then
  docker compose --env-file .env.example config -q >/dev/null 2>&1 \
    && ok "docker-compose.yml valide" || fail "docker-compose.yml invalide"
else
  echo "  [AVERT] docker compose absent : validation ignorée"
fi
# La base ne doit pas publier de port : on cherche "ports:" dans le bloc db
if awk '/^  db:/{f=1;next} /^  [a-z]+:/{f=0} f&&/^[[:space:]]+ports:/{found=1} END{exit !found}' docker-compose.yml; then
  fail "la base de données publie un port"
else
  ok "port de la base non publié"
fi

echo "== 4. Aucun secret dans Git =="
if git rev-parse --git-dir >/dev/null 2>&1; then
  if git ls-files | grep -Eq '(^|/)\.env$|\.pem$|\.key$'; then
    fail "un fichier .env / clé est suivi par Git"
  else
    ok "aucun .env ni clé suivi par Git"
  fi
  if git ls-files -z | xargs -0 grep -IlE 'BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY' 2>/dev/null | grep -q .; then
    fail "clé privée trouvée dans le dépôt"
  else
    ok "aucune clé privée dans le dépôt"
  fi
else
  echo "  [AVERT] pas un dépôt Git : contrôle ignoré"
fi

if [ "$RUN_TESTS" -eq 1 ]; then
  echo "== 5. Tests du backend =="
  if (cd antigaspi-backend && mvn -B -q test); then ok "mvn test"; else fail "mvn test"; fi
fi

if [ -n "$HEALTH_URL" ]; then
  echo "== 6. Santé de l'application =="
  if curl -fs --max-time 5 "$HEALTH_URL/health" | grep -q '"UP"'; then
    ok "$HEALTH_URL/health répond UP"
  else
    fail "$HEALTH_URL/health ne répond pas UP"
  fi
fi

echo
if [ "$ERRORS" -eq 0 ]; then
  echo "Tous les contrôles sont passés."
  exit 0
fi
echo "$ERRORS contrôle(s) en échec."
exit 1
