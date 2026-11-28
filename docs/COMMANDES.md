# Toutes les commandes, dans l'ordre

Remplacez `<utilisateur>` par votre nom d'utilisateur GitLab et `antigaspi` par le nom de votre projet.

## 0. Prérequis
Git, Docker (avec Compose), un compte GitLab (gitlab.com).

## 1. Lancer en local (point 4 : Compose)
```bash
cp .env.example .env              # puis changez les mots de passe dans .env
docker compose up -d --build
docker compose ps                 # db, backend, frontend doivent être "healthy"
curl http://localhost:8080/health # {"status":"UP"}
```
Application : http://localhost:8080 (comptes `client@demo.tn` / `commercant@demo.tn` / `admin@demo.tn`, mot de passe `Demo1234`).

Preuves pour la soutenance :
```bash
docker compose port db 3306                 # rien : le port de la base n'est pas publié
docker volume ls | grep antigaspi           # volumes db_data et uploads
docker compose down && docker compose up -d # les données persistent
```

## 2. Contrôle par script (point 2)
```bash
./scripts/check.sh; echo "code retour = $?"          # 0 si tout va bien
./scripts/check.sh --tests --health http://localhost:8080
```
Pour montrer un échec : `mv README.md /tmp/ && ./scripts/check.sh; echo $?` (code 1), puis `mv /tmp/README.md .`

## 3. Git et GitLab (point 1)
Créez sur gitlab.com un projet **vide** (sans README) nommé `antigaspi`, puis :
```bash
git init -b main
git add .
git status                                 # .env ne doit PAS apparaître
git commit -m "feat: projet AntiGaspi avec chaîne DevOps"
git remote add origin https://gitlab.com/<utilisateur>/antigaspi.git
git push -u origin main
```
Le pipeline démarre sur `main` (Build > Pipelines). Il publie les images `:<sha>` dans Deploy > Container Registry.

> Les runners partagés de gitlab.com exigent parfois la vérification du compte (Docker-in-Docker).

## 4. Merge request avec pipeline vert (point 5)
```bash
git switch -c feature/readme
echo "" >> README.md
git add README.md && git commit -m "docs: précision README"
git push -u origin feature/readme
```
Ouvrez le lien affiché par `git push` (ou Code > Merge requests > New). Attendez le pipeline vert, puis **Merge**.

## 5. Merge request avec pipeline en échec (soutenance)
```bash
git switch main && git pull
git switch -c demo/echec
sed -i 's/value("UP")/value("DOWN")/' antigaspi-backend/src/test/java/com/antigaspi/HealthTest.java
git add -A && git commit -m "test: casse volontaire pour la démonstration"
git push -u origin demo/echec
```
Ouvrez la merge request : le pipeline devient rouge. Cliquez sur le job `test-backend` : la première erreur utile est `HealthTest ... expected: DOWN but was: UP`. Le rapport est dans Artefacts / l'onglet Tests. Ne fusionnez pas cette MR.

## 6. Livrer v1.0.0 (point 6)
Après fusion de la MR verte, attendez que le pipeline de `main` soit vert (il construit l'image du dernier commit), puis :
```bash
git switch main && git pull
git tag v1.0.0
git push origin v1.0.0
```
Le job `release-images` re-étiquette l'image du commit en `v1.0.0` (aucune reconstruction). Vérifiez dans Container Registry.

## 7. Mettre en service en environnement de test
Créez un jeton : GitLab > Settings > Access tokens (portée `read_registry`), puis :
```bash
docker login registry.gitlab.com -u <utilisateur>      # mot de passe = le jeton
# Dans .env : REGISTRY_IMAGE=registry.gitlab.com/<utilisateur>/antigaspi
./scripts/deploy.sh v1.0.0
docker compose ps
curl http://localhost:8080/health
```

## 8. Retour arrière (point 7)
Faites une 2e version (MR, fusion, puis tag) :
```bash
git switch main && git pull
git tag v1.0.1 && git push origin v1.0.1
./scripts/deploy.sh v1.0.1
docker compose ps --format '{{.Service}} {{.Image}}'   # :v1.0.1
./scripts/rollback.sh                                   # retour à v1.0.0
docker compose ps --format '{{.Service}} {{.Image}}'   # :v1.0.0
curl http://localhost:8080/health
```

## 9. Bonus
**Protection de la merge request (+1)** : Settings > Merge requests > cocher **Pipelines must succeed**. Ou par l'API :
```bash
curl --request PUT --header "PRIVATE-TOKEN: <jeton_api>" \
  "https://gitlab.com/api/v4/projects/<id_projet>?only_allow_merge_if_pipeline_succeeds=true"
```
Preuve : la MR `demo/echec` a son bouton Merge désactivé.

**Déploiement automatique sur tag (+2)** : le job `deploy-test` est déjà dans `.gitlab-ci.yml`. Créez dans Settings > CI/CD > Variables : `DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_PATH` (dossier du dépôt cloné sur le serveur), `SSH_PRIVATE_KEY` (type **File**). Le serveur doit avoir Docker, le dépôt cloné, un `.env` et être connecté au registre (`docker login`). Ensuite, chaque tag `vX.Y.Z` déclenche la mise en service puis le contrôle de santé.

**Matrice de versions (+1)** : déjà en place (`parallel: matrix` Java 17 et 21 dans `test-backend`). Expliquez en soutenance que le projet compile avec `release 17` et que le job Java 21 vérifie la compatibilité avec le JDK suivant.

## 10. À rendre
- Dépôt GitLab (README = démarrage en une commande).
- URL d'un pipeline vert et d'un pipeline en échec (Build > Pipelines > clic sur le pipeline).
- `docs/FICHE.md` complétée, exportée en PDF d'une page.
