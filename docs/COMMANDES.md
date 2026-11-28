# Toutes les commandes, dans l'ordre (GitHub)

Remplacez `<utilisateur>` par votre nom d'utilisateur GitHub (en minuscules pour les images) et `antigaspi` par le nom de votre dépôt.

## 1. Lancer en local (point 4 : Compose)
```bash
cp .env.example .env              # puis changez les mots de passe dans .env
docker compose up -d --build
docker compose ps                 # db, backend, frontend doivent être "healthy"
curl http://localhost:8080/health # {"status":"UP"}
```
Si le port 8080 est pris : `sed -i 's/^APP_PORT=.*/APP_PORT=8088/' .env` puis `docker compose up -d`.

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

## 3. Git et GitHub (point 1)
```bash
git status                                  # .env ne doit PAS apparaître
git add -A && git commit -m "feat: chaîne DevOps"
git push origin main
```
Le workflow **CI** démarre (onglet *Actions*). Sur `main`, il publie les images `ghcr.io/<utilisateur>/antigaspi/backend:<sha>` et `/frontend:<sha>` (onglet *Packages* du profil ou du dépôt).

## 4. Pull request avec pipeline vert (point 5)
```bash
git switch -c feature/readme
echo "" >> README.md
git add README.md && git commit -m "docs: précision README"
git push -u origin feature/readme
```
Ouvrez le lien affiché par `git push` (ou *Pull requests > New*). Attendez les coches vertes, puis **Merge pull request**.
Le rapport de tests est dans *Actions > le run > Artifacts > rapport-tests-java17*.

## 5. Pull request en échec (soutenance)
```bash
git switch main && git pull
git switch -c demo/echec
sed -i 's/value("UP")/value("DOWN")/' antigaspi-backend/src/test/java/com/antigaspi/HealthTest.java
git add -A && git commit -m "test: casse volontaire"
git push -u origin demo/echec
```
Ouvrez la PR : le job `test-backend` devient rouge. Dans son journal, l'erreur utile est `expected: DOWN but was: UP`. Ne fusionnez pas cette PR.

## 6. Livrer v1.0.0 (point 6)
Après fusion de la PR verte, attendez que le run CI de `main` soit vert (il construit l'image du dernier commit), puis :
```bash
git switch main && git pull
git tag v1.0.0
git push origin v1.0.0
```
Le workflow **Release** re-étiquette l'image du commit en `v1.0.0` (aucune reconstruction). Vérifiez dans *Packages*.

## 7. Mettre en service en environnement de test
Créez un jeton classique : GitHub > Settings > Developer settings > Personal access tokens (classic), portée `read:packages`.
```bash
echo "<jeton>" | docker login ghcr.io -u <utilisateur> --password-stdin
# Dans .env : REGISTRY_IMAGE=ghcr.io/<utilisateur>/antigaspi
./scripts/deploy.sh v1.0.0
docker compose ps
curl http://localhost:${APP_PORT:-8080}/health
```
Si le téléchargement est refusé (`denied`), rendez le package public ou vérifiez la portée du jeton : Packages > le package > Package settings.

## 8. Retour arrière (point 7)
```bash
git tag v1.0.1 && git push origin v1.0.1
./scripts/deploy.sh v1.0.1
docker compose ps --format '{{.Service}} {{.Image}}'   # :v1.0.1
./scripts/rollback.sh                                   # retour à v1.0.0
docker compose ps --format '{{.Service}} {{.Image}}'   # :v1.0.0
curl http://localhost:${APP_PORT:-8080}/health
```
(Le tag `v1.0.1` doit pointer un commit déjà construit sur `main` : faites d'abord une petite PR fusionnée.)

## 9. Bonus
**Protection de la branche (+1)** : Settings > Branches > *Add branch protection rule* sur `main` : cocher *Require a pull request before merging* et *Require status checks to pass before merging*, puis sélectionner `test-backend (Java 17)`, `test-backend (Java 21)`, `test-frontend`, `check-script`. Preuve : la PR `demo/echec` a son bouton Merge bloqué.
> Sur un dépôt **privé** avec un compte gratuit, cette protection n'est pas disponible : rendez le dépôt public ou utilisez un dépôt public pour la démonstration.

**Déploiement automatique sur tag (+2)** : le job `deploy-test` est dans `.github/workflows/release.yml`. Créez dans Settings > Secrets and variables > Actions : les *variables* `DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_PATH` et le *secret* `SSH_PRIVATE_KEY`. Le serveur doit avoir Docker, le dépôt cloné, un `.env` et être connecté à ghcr.io (`docker login`). Chaque tag `vX.Y.Z` déclenche alors la mise en service puis le contrôle de santé.

**Matrice de versions (+1)** : déjà en place (`matrix: java: [17, 21]` dans `ci.yml`). Expliquez que le projet compile avec `release 17` et que le job Java 21 vérifie la compatibilité avec le JDK suivant.

## 10. À rendre
- Dépôt GitHub (README = démarrage en une commande).
- URL d'un run CI réussi et d'un run en échec (onglet *Actions*).
- `docs/FICHE.md` complétée, exportée en PDF d'une page.
