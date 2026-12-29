# Conteneurs Docker

## Lancer toute l'application

Prérequis : Docker démarré. Depuis la racine du dépôt :

1. Copier `.env.example` en `.env` et choisir les mots de passe
2. `docker compose up -d --build --wait`
3. Ouvrir `http://localhost:8088`

La première construction télécharge les outils et les bibliothèques. Les suivantes utilisent le cache.

| Commande | Effet |
|----------|-------|
| `docker compose logs -f api` | Suivre les logs de l'API |
| `docker compose down` | Arrêter, en gardant les données |
| `docker compose down -v` | Arrêter et **effacer** la base et les pièces jointes |

Pour développer, `backend/compose.yaml` démarre seulement la base.

## Architecture

```
navigateur → site (nginx, 8088) → /api → api (Spring Boot) → postgres
```

Seul le site a un port ouvert, et uniquement sur ce PC. L'API et la base sont sur un réseau interne, sans accès à Internet.

## Choix techniques

| Choix | Raison |
|-------|--------|
| Construction en deux temps | Le compilateur, le code source et Node.js ne sont pas dans l'image finale |
| Paquets Alpine mis à jour à la construction | L'image officielle contient parfois des failles déjà corrigées |
| Site construit sur Alpine avec nginx seul | Moins de composants, donc moins de failles à suivre |
| Couches Spring Boot séparées | Un changement de code ne renvoie que notre code, pas toutes les bibliothèques |
| Utilisateur non root, donné par son numéro | Kubernetes peut vérifier que le conteneur n'est pas root |
| Disque en lecture seule, aucun droit système | Un attaquant ne peut pas modifier l'application |
| Santé de l'API vérifiée sur `readiness` | Le site ne démarre que lorsque l'API joint sa base |
| `/api` ajouté par Compose, pas dans l'image du site | Dans Kubernetes, la Gateway fera ce travail avec la même image |
| Tests hors de la construction | Ils lancent un vrai PostgreSQL avec Testcontainers, donc ont besoin de Docker |

## Vérifié le 2026-12-29

- 26 parcours Playwright, sur ordinateur et téléphone, contre les conteneurs
- Comptes, déclarations, actes et pièces jointes conservés après suppression et recréation des conteneurs
- Arrêt propre de l'API : les requêtes en cours se terminent
- Base arrêtée : l'API sort du trafic (`readiness`) sans être redémarrée (`liveness`), puis revient seule

| Image | Taille | Mémoire utilisée après les contrôles de base |
|-------|--------|---------------------|
| API | 443 Mo | 346 Mo |
| Site | 28 Mo | 15 Mo |

## Limites

- Les pièces jointes sont sur le disque : une seule copie de l'API est possible tant que le stockage S3 n'existe pas
- Pas de HTTPS en local. Le cookie `XSRF-TOKEN` devient `Secure` derrière une Gateway HTTPS
- Les images de base sont suivies par étiquette, pas par empreinte. À revoir avec la CI, qui pourra proposer les mises à jour
