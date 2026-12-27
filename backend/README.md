# Back-end

API Spring Boot 4.2 en Java 21, avec PostgreSQL 18 et Flyway.

## Lancer en local

Prérequis : JDK 21 et Docker démarré. Depuis le dossier `backend/` :

1. Copier `.env.example` en `.env` et choisir les mots de passe (base et premier administrateur)
2. `docker compose up -d --wait` démarre PostgreSQL
3. `./mvnw spring-boot:run` démarre l'API (sous PowerShell : `.\mvnw spring-boot:run`)

| Adresse | Contenu |
|---------|---------|
| `localhost:8080` | API (connexion, comptes, déclarations et actes) |
| `localhost:8081/actuator/health/liveness` | L'application est-elle vivante ? |
| `localhost:8081/actuator/health/readiness` | Peut-elle recevoir du trafic, base comprise ? |
| `localhost:8081/actuator/prometheus` | Métriques |

## Tests

`./mvnw verify` démarre un PostgreSQL jetable avec Testcontainers : Docker doit tourner, mais pas la base locale.

## Choix techniques

| Choix | Raison |
|-------|--------|
| Flyway crée les tables, Hibernate vérifie seulement | Chaque changement de schéma est versionné, relu et rejoué à l'identique partout |
| Tests sur un vrai PostgreSQL, pas H2 | JSONB, triggers et contraintes ne se comportent pas pareil ailleurs |
| Règles essentielles aussi dans la base | Un bug Java ne peut pas modifier un acte établi |
| Port 8081 séparé pour les sondes et métriques | Kubernetes y accède sans les exposer avec l'API |
| La base compte dans `readiness`, pas dans `liveness` | Si la base tombe, le pod ne reçoit plus de trafic, mais n'est pas redémarré pour rien |
| Aucun mot de passe par défaut | L'application refuse de démarrer sans configuration, plutôt que de tourner avec un secret connu |
| Détail des erreurs SQL masqué | PostgreSQL y recopie les données refusées, un e-mail par exemple |
| Pièces jointes dans `donnees/pieces` | Dossier local, ignoré par Git, à changer avec `STOCKAGE_DOSSIER` |

Le profil `prod` écrit les logs en JSON et exige `URL_PUBLIQUE`, l’adresse du site inscrite dans les QR codes.
