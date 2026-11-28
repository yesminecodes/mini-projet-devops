# AntiGaspi — chaîne DevOps

Application web anti-gaspillage : **React (Vite)** + **Spring Boot** + **MySQL**, conteneurisée avec Docker, assemblée avec Docker Compose, testée et livrée par GitHub Actions.

```
antigaspi/
├── antigaspi-backend/     API Spring Boot (port 8081, route /health)
├── antigaspi-client/      Interface React servie par nginx (port 8080)
├── docker-compose.yml     db + backend + frontend
├── .github/workflows/     CI (test -> build) et Release (tag -> publication -> déploiement)
├── scripts/
│   ├── check.sh           contrôle (code retour 0 / non nul)
│   ├── deploy.sh          mise en service d'une version publiée + contrôle de santé
│   └── rollback.sh        retour à la version précédente
└── docs/                  fiche d'une page + toutes les commandes
```

## Démarrer en une commande

```bash
cp .env.example .env && docker compose up -d --build
```

Puis ouvrir <http://localhost:8080>.
Comptes de démonstration : `client@demo.tn`, `commercant@demo.tn`, `admin@demo.tn` (mot de passe `Demo1234`).

Vérifier : `curl http://localhost:8080/health` renvoie `{"status":"UP"}`.
Arrêter : `docker compose down` (les données MySQL et les photos sont conservées dans des volumes ; `docker compose down -v` les supprime).

## Contrôles et tests

```bash
./scripts/check.sh                                  # contrôles statiques
./scripts/check.sh --tests                          # + tests Maven
./scripts/check.sh --health http://localhost:8080   # + contrôle de santé
cd antigaspi-backend && mvn test                    # tests seuls
```

## Livrer et revenir en arrière

```bash
git tag v1.0.0 && git push origin v1.0.0     # le workflow Release publie l image v1.0.0
./scripts/deploy.sh v1.0.0                   # mise en service + contrôle de santé
./scripts/rollback.sh                        # retour à la version précédente
```

Toutes les commandes détaillées : [docs/COMMANDES.md](docs/COMMANDES.md).

