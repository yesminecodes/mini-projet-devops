# Fiche — Projet DevOps AntiGaspi

**Étudiant :** _à compléter_  **Dépôt :** _lien GitLab_

## 1. Architecture

```
Navigateur ──► frontend (nginx, :8080) ──/api──► backend (Spring Boot, :8081) ──► db (MySQL 8.4)
                                                      │                              │
                                                  volume uploads                 volume db_data
```

- **frontend** : build React (Vite) servi par `nginx-unprivileged`, qui relaie `/api` et `/health` vers le backend par son nom de service.
- **backend** : Spring Boot 3.3 / Java 17, image multi-étapes, utilisateur non root, `HEALTHCHECK` sur `/health`.
- **db** : MySQL 8.4, port **non publié**, volume `db_data`, démarrage du backend conditionné à la santé de la base.
- **Pipeline GitLab CI** : `test` (Java 17 et 21, build React, `check.sh`) → `build` (`needs`, images taguées par SHA) → `release` (tag `vX.Y.Z` : image re-étiquetée, jamais reconstruite) → `deploy` (SSH + `deploy.sh`).

## 2. Version mise en service

- Version : **v_._._** (_à compléter_)
- Image : `registry.gitlab.com/<utilisateur>/<projet>/backend:v_._._` et `/frontend:v_._._`
- Environnement de test : _machine / adresse_
- Contrôle de santé : `curl http://<hôte>:8080/health` → `{"status":"UP"}`

## 3. Déroulé du retour arrière

1. État initial : `v1.0.1` en service (`docker compose ps` montre les images `:v1.0.1`).
2. Problème constaté sur `v1.0.1` (_décrire_).
3. `./scripts/rollback.sh` : le script lit `.deployed_versions`, repère `v1.0.0`, tire l'image déjà publiée et relance `docker compose up -d --no-build`.
4. `/health` répond `UP` : le script confirme la mise en service de `v1.0.0`.
5. Vérification : `docker compose ps` montre de nouveau `:v1.0.0` ; les données MySQL sont intactes (volume).
