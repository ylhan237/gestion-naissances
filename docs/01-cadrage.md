# Cadrage : plateforme de gestion des naissances

Validé le 2026-12-27.

## Problème

Dans une mairie au Cameroun, l'acte de naissance est rédigé à la main : déplacements, attente, erreurs de saisie, registres difficiles à consulter.

## Principe

Le parent prépare sa déclaration en ligne, la mairie contrôle et valide. L'acte n'est jamais créé sans validation humaine.

## Rôles

| Rôle | Actions |
|------|---------|
| Parent | Déclare une naissance, joint les pièces, corrige, suit l'avancement |
| Agent (secrétaire d’état civil) | Vérifie les dossiers, demande une correction, contresigne et transmet, saisit au guichet |
| Officier d'état civil | Valide et signe, ou rejette. Sa validation déclenche la création de l'acte |
| Admin | Gère les comptes et les rôles |

## Parcours

1. Le parent remplit le formulaire et joint le certificat de naissance de l'hôpital et les pièces d'identité.
2. L'agent vérifie le dossier, puis le transmet ou demande une correction.
3. L'officier valide ou rejette.
4. La plateforme attribue un numéro et génère l'acte en PDF avec un QR code de vérification.
5. Le parent retire l'acte signé à la mairie.

## Statuts

`BROUILLON` → `SOUMISE` → `EN_VERIFICATION` → `A_CORRIGER` ou `TRANSMISE` → `VALIDEE` ou `REJETEE`

Une déclaration `A_CORRIGER` repasse à `SOUMISE` après correction.

## Version 1

- Connexion et 4 rôles
- Déclaration, pièces jointes, suivi
- Saisie au guichet par un agent
- Vérification, validation, historique des actions
- Acte PDF avec QR code
- Interface en français et en anglais
- Recherche d'un acte

## Hors version 1

Notifications SMS ou e-mail, paiement, compte hôpital, plusieurs mairies, signature électronique, statistiques.

## Architecture

- Front-end : React
- Back-end : une seule API Spring Boot (pas de microservices, inutiles à cette échelle)
- Base de données : PostgreSQL
- Déploiement : Docker, puis Kubernetes sur 2 machines virtuelles, puis AWS EKS (axe majeur, voir `05-deploiement.md`)

## Contraintes

- Projet de démonstration : données fictives uniquement
- Un usage réel exigerait l'accord des autorités camerounaises
