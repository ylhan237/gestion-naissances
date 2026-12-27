# Acte de naissance

Exemple produit par l'application : [exemple-acte.pdf](exemple-acte.pdf). Données fictives.

## Ce qui se passe quand l'officier valide

1. Le dossier passe à `VALIDEE`, et l'historique le note.
2. Le registre de l'année donne le numéro suivant, par exemple `2026/0001`.
3. L'acte est dessiné en PDF, avec son QR code.
4. Le PDF est rangé dans le stockage, et l'acte est inscrit dans la base.

**Tout réussit, ou rien n'est gardé.** C'est une transaction. Si le disque tombe en panne à l'étape 4, le dossier redevient « transmis » et le numéro est rendu.

## Des numéros sans trou ni doublon

Le compteur est une ligne de la base, verrouillée pendant la validation. Si deux officiers valident au même instant, le second attend quelques millisecondes et reçoit le numéro suivant. Cela marche aussi avec plusieurs copies de l'API, car le verrou est dans PostgreSQL et non dans l'application.

## Le PDF

| Choix | Raison |
|-------|--------|
| PDF créé une seule fois, puis conservé avec son empreinte SHA-256 | Un acte ne change jamais. Un fichier modifié sur le disque est refusé |
| Police Noto Sans incluse dans l'application | Même rendu partout, y compris dans un conteneur sans police. Elle écrit aussi ɛ, ɔ, ŋ |
| Dates en chiffres puis en lettres | Ordonnance 81/002, article 16 |
| Rubriques du père vides s'il n'est pas déclaré | « Père inconnu » est interdit, article 34 |
| Espace vide au-dessus des noms | En version 1, l'acte est signé à la main à la mairie |
| Le secrétaire et l'officier sont deux personnes différentes | Ordonnance 81/002, article 14. Contrôlé dans le code et dans la base |

## Vérifier un acte

Le QR code ouvre une page publique qui répond : authentique ou non, numéro, date. **Aucun nom n'est affiché.** Le code imprimé dessous sert si l'on ne peut pas scanner.

Le code est aléatoire, et non le numéro de l'acte : des numéros qui se suivent se devinent, un code de 80 bits non.

**Limite :** quelqu'un peut recopier un vrai QR code sur un faux papier. La page affiche donc le numéro et la date, à comparer avec le document.

## Routes

| Route | Accès |
|-------|-------|
| `POST /api/declarations/{id}/actions` avec `VALIDER` | Officier |
| `GET /api/actes?recherche=...` | Agent, officier. Numéro exact ou nom de l'enfant |
| `GET /api/actes/{id}/pdf` | Agent, officier |
| `GET /api/verification/{code}` | Public |

Le parent voit le numéro de l'acte dans son dossier et le retire signé à la mairie. Il ne télécharge pas le PDF, qui n'est pas encore signé.

## Pour le déploiement

`URL_PUBLIQUE`, l'adresse du site inscrite dans le QR code, est obligatoire en production. L'application refuse de démarrer sans elle : une mauvaise adresse resterait imprimée pour toujours.
