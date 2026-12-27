# Connexion et rôles

## En bref

1. Le site envoie l'e-mail et le mot de passe.
2. L'API vérifie, puis ouvre une session dans PostgreSQL.
3. Le navigateur reçoit un cookie contenant seulement le numéro de cette session.
4. À chaque requête, l'API retrouve la session, donc le compte et son rôle, et accepte ou refuse.

C'est un vestiaire : on garde un ticket, le manteau reste derrière le comptoir.

## Session ou JWT ?

| | Session en base (retenu) | JWT |
|---|---|---|
| Couper un accès | Immédiat, on supprime la session | Le jeton reste valable jusqu'à son expiration |
| Plusieurs pods | Oui, la session est dans PostgreSQL | Oui, rien à partager |
| Secret à gérer | Aucun | Une clé de signature à protéger et à renouveler |
| Coût | Lectures et écritures en base à chaque requête | Aucune lecture en base |

Ici, un agent qui quitte la mairie doit perdre son accès tout de suite. C'est ce qui décide. Si le trafic l'exigeait, les sessions passeraient dans Redis.

## Routes

| Route | Accès | Rôle |
|-------|-------|------|
| `POST /api/auth/inscription` | Public | Crée un compte, toujours PARENT |
| `POST /api/auth/connexion` | Public | Formulaire `email` et `motDePasse`, répond 204 ou 401 |
| `POST /api/auth/deconnexion` | Public | Ferme la session |
| `GET /api/auth/moi` | Connecté | Compte en cours |
| `POST /api/auth/mot-de-passe` | Connecté | Change le mot de passe et ferme toutes les sessions du compte |
| `GET /api/admin/utilisateurs?recherche=...&page=0` | ADMIN | Liste des comptes, recherche par nom ou e-mail |
| `POST /api/admin/utilisateurs` | ADMIN | Crée un compte avec un mot de passe provisoire |
| `PUT /api/admin/utilisateurs/{id}/acces` | ADMIN | Change le rôle, active ou désactive |
| `POST /api/admin/utilisateurs/{id}/mot-de-passe-provisoire` | ADMIN | Réinitialise un mot de passe oublié |

Toute autre adresse est refusée par défaut. 401 : « je ne sais pas qui vous êtes ». 403 : « je vous connais, mais vous n'avez pas le droit », ou jeton CSRF absent.

## Protections

| Risque | Réponse |
|--------|---------|
| Vol de la base | Mots de passe hachés avec BCrypt, impossibles à relire |
| Essais répétés | Compte bloqué 15 minutes après 5 échecs, compteur commun à tous les pods |
| Vol du cookie par un script | Cookie `HttpOnly`, illisible en JavaScript, et `Secure` en production |
| Requête forgée depuis un autre site (CSRF) | Cookie `SameSite=Strict` et jeton CSRF à renvoyer dans l'en-tête `X-XSRF-TOKEN` |
| Agent qui signe à la place d'un autre | Mot de passe provisoire : aucun droit tant qu'il n'est pas changé |
| Deviner les comptes à la connexion | Même réponse 401 dans tous les cas d'échec |

## Limites connues

- L'inscription révèle si un e-mail est déjà utilisé. L'éviter demande un e-mail de confirmation, hors version 1.
- Un tiers peut bloquer un compte 15 minutes en se trompant exprès. Une limite par adresse IP sera ajoutée devant l'API lors du déploiement.
- Pas de double authentification. Un usage réel devrait l'exiger pour les agents et les officiers.
