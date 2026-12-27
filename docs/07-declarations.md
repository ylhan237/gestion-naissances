# Déclarations de naissance

## Le circuit

```mermaid
stateDiagram-v2
    [*] --> BROUILLON
    BROUILLON --> SOUMISE : parent ou guichet envoie
    SOUMISE --> EN_VERIFICATION : agent prend en charge
    EN_VERIFICATION --> A_CORRIGER : agent demande une correction
    A_CORRIGER --> SOUMISE : parent ou guichet renvoie
    EN_VERIFICATION --> TRANSMISE : agent transmet
    TRANSMISE --> REJETEE : officier rejette
    TRANSMISE --> VALIDEE : officier valide
```

La validation crée l'acte dans la même opération, voir `08-actes.md`.

## Qui voit quoi

| Rôle | Voit | Modifie |
|------|------|---------|
| Parent | Ses propres déclarations | Les siennes, en brouillon ou à corriger |
| Agent | Tout, sauf les brouillons des parents | Seulement les dossiers saisis au guichet |
| Officier | Les dossiers transmis, validés ou rejetés | Rien, il décide |
| Admin | Aucun dossier, il gère les comptes | Rien |

Demander le dossier d'un autre répond 404, comme s'il n'existait pas.

## Routes

| Route | Effet |
|-------|-------|
| `POST /api/declarations` | Crée un brouillon, même vide |
| `GET /api/declarations?statut=SOUMISE&recherche=...&page=0` | Liste selon le rôle. La mairie cherche par référence, nom de l'enfant ou de la mère |
| `GET /api/declarations/{id}` | Dossier, pièces, historique et actions possibles |
| `PUT /api/declarations/{id}` | Modifie le contenu |
| `POST /api/declarations/{id}/actions` | `SOUMETTRE`, `PRENDRE_EN_CHARGE`, `DEMANDER_CORRECTION`, `TRANSMETTRE`, `VALIDER`, `REJETER` |
| `POST /api/declarations/{id}/pieces?type=...` | Ajoute un fichier |
| `GET` ou `DELETE /api/declarations/{id}/pieces/{pieceId}` | Télécharge ou supprime un fichier |

## Règles contrôlées à l'envoi

- Renseignements complets sur l'enfant, le déclarant et la mère. Pour le père, seulement s'il est déclaré
- Certificat de naissance et pièce d'identité de chaque parent déclaré
- Naissance de moins de 90 jours à la date du premier envoi (`DELAI_DECLARATION_JOURS`), à l'heure du Cameroun

## Deux personnes sur le même dossier

Chaque dossier porte un numéro de version. Le site renvoie celui qu'il a affiché. S'il a changé entre-temps, la demande est refusée avec `VERSION_PERIMEE` : personne n'écrase le travail d'un autre sans le savoir.

## Fichiers

| Risque | Réponse |
|--------|---------|
| Faux PDF | Le début du fichier est lu, l'extension ne suffit pas. PDF, JPEG et PNG seulement |
| Disque rempli | 5 Mo par fichier, 10 fichiers par dossier, 10 brouillons par parent |
| Fichier modifié sur le disque | Empreinte SHA-256 vérifiée à chaque téléchargement |
| Fichier exécuté dans le navigateur | Toujours téléchargé, jamais ouvert dans la page |

Il n'y a pas d'antivirus : un usage réel devrait en ajouter un.

## À prévoir pour le déploiement

Les fichiers sont sur le disque (`STOCKAGE_DOSSIER`). **Avec plusieurs pods, chacun aurait son propre disque** : un fichier reçu par l'un serait introuvable pour les autres. Le code passe par une interface `Stockage`, donc une version compatible S3 remplacera le disque avant le passage à plusieurs copies.
