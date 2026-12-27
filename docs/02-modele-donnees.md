| Sessions en base, pas de JWT | Voir `06-connexion.md` |
# Modèle de données

## Vue d'ensemble

```mermaid
erDiagram
    UTILISATEUR ||--o{ DECLARATION : saisit
    DECLARATION ||--|{ PARENT : mentionne
    DECLARATION ||--o{ PIECE_JOINTE : contient
    DECLARATION ||--o{ HISTORIQUE : trace
    DECLARATION ||--o| ACTE_NAISSANCE : produit
    UTILISATEUR ||--o{ HISTORIQUE : effectue
    UTILISATEUR ||--o{ ACTE_NAISSANCE : valide
```

## Tables

### utilisateur

`id`, `nom`, `prenoms`, `email` (unique), `telephone`, `mot_de_passe_hash`, `role` (PARENT, AGENT, OFFICIER, ADMIN), `langue` (FR, EN), `actif`, `cree_le`

Connexion : `mot_de_passe_provisoire`, `echecs_connexion`, `bloque_jusqu_a`

### spring_session, spring_session_attributes

Tables techniques de Spring Session : les connexions en cours, communes à toutes les instances de l'API.

### declaration

- Suivi : `id`, `reference` (unique), `statut`, `canal` (EN_LIGNE, GUICHET), `saisie_par_id`, `version`, `cree_le`, `modifiee_le`, `soumise_le`
- Déclarant : `declarant_nom`, `declarant_prenoms`, `declarant_qualite` (PERE, MERE, AUTRE), `declarant_telephone`
- Enfant : `enfant_nom`, `enfant_prenoms`, `enfant_sexe`, `date_naissance`, `heure_naissance`, `lieu_naissance`, `etablissement_sante`
- Filiation : `pere_declare`, vrai seulement si les parents sont mariés ou si le père a reconnu l'enfant

Contrainte : seul un brouillon peut être incomplet.

### parent

`id`, `declaration_id`, `type` (PERE, MERE), `nom`, `prenoms`, `date_naissance`, `lieu_naissance`, `nationalite`, `profession`, `domicile`, `numero_piece_identite`

Contrainte : un seul père et une seule mère par déclaration. Mère obligatoire, père facultatif.

### piece_jointe

`id`, `declaration_id`, `type` (CERTIFICAT_NAISSANCE, PIECE_IDENTITE_PERE, PIECE_IDENTITE_MERE, AUTRE), `nom_fichier`, `type_mime`, `taille`, `sha256`, `cle_stockage`, `ajoutee_le`

### acte_naissance

`id`, `declaration_id` (unique), `annee`, `numero_ordre`, `secretaire_id`, `secretaire_signe_le`, `officier_id`, `officier_signe_le`, `etabli_le`, `contenu` (JSONB), `jeton_verification` (unique), `pdf_cle_stockage`, `pdf_sha256`

Contrainte : (`annee`, `numero_ordre`) unique.

### historique

`id`, `declaration_id`, `utilisateur_id`, `ancien_statut`, `nouveau_statut`, `commentaire`, `cree_le`

### compteur_acte

`annee` (clé primaire), `dernier_numero`

## Choix de conception

| Choix | Raison |
|-------|--------|
| Déclaration et acte séparés | Une déclaration se corrige, un acte établi ne change plus |
| `contenu` figé en JSONB dans l'acte | L'acte reste identique même si une autre donnée est modifiée ensuite |
| `compteur_acte` plutôt qu'une séquence PostgreSQL | Une séquence laisse des trous en cas d'annulation, un registre ne doit pas en avoir |
| `version` sur la déclaration | Empêche deux agents d'écraser leurs modifications (verrouillage optimiste) |
| Fichiers hors de la base | Base légère, et stockage remplaçable par S3 lors du passage sur AWS |
| `historique` en ajout seul | Traçabilité : aucune modification ni suppression |
| Une déclaration par enfant | Cas des jumeaux : un acte chacun |
| Jeton aléatoire dans le QR code | Impossible de deviner l'adresse d'un autre acte |

## Règles métier

- Seul un OFFICIER peut passer une déclaration à `VALIDEE`
- Un commentaire est obligatoire pour `A_CORRIGER` et `REJETEE`
- L'acte exige deux signataires différents : l'agent secrétaire, puis l'officier
- Un parent ne voit que ses propres déclarations
- La page publique du QR code affiche un minimum : acte authentique ou non, numéro, date d'établissement
- Le délai de déclaration est un paramètre de configuration (90 jours par défaut). Hors délai, la plateforme bloque la soumission et oriente vers la mairie

## Cadre légal et format de l'acte

### Sources lues

| Source | Ce qu'elle apporte |
|--------|--------------------|
| [Formulaire d'acte de la commune de Foumban](https://www.communedefoumban.org/wp-content/uploads/2021/01/COPIE-DACTE-DE-NAISSANCE-1.pdf) | Modèle bilingue complet, base de nos rubriques |
| [Ordonnance n° 81/002 du 29 juin 1981](http://jafbase.fr/docAfrique/Cameroun/ordonnance%20etat-civil%20cameroun.pdf) | Règles ci-dessous (version d'origine) |
| Loi n° 2024/001 du 24 juillet 2024 sur les archives (articles 19 et 22) | Registres non communicables au public pendant 100 ans, intégrité des documents électroniques |

### Règles tirées de l'ordonnance de 1981

| Article | Règle | Effet dans la plateforme |
|---------|-------|--------------------------|
| 14 | L'acte est signé par l'officier **et** par le secrétaire du centre. La qualité du déclarant y figure | Deux signatures, `declarant_qualite` obligatoire |
| 16 | Numéros dans l'ordre d'inscription, par centre et par année. Dates en chiffres reprises en lettres | `compteur_acte`, dates en toutes lettres |
| 34 | Date et lieu de naissance, puis noms, âge, profession et domicile des parents. Père nommé seulement si l'enfant est légitime ou reconnu | Champs des parents, question posée avant de saisir le père |
| 34 | La mention « père inconnu » est interdite | Rubrique laissée vide |

### Limites

- L'ordonnance a été modifiée en 2011, puis une loi n° 2024/016 du 23 décembre 2024 a réorganisé l'état civil. Son texte n'a pas été lu : ces règles sont à revérifier avant tout usage réel.
- Le délai de 90 jours est confirmé par des sources secondaires, dont le [profil Cameroun du gouvernement britannique](https://www.gov.uk/government/publications/cameroon-knowledge-base-profile/cameroon-knowledge-base-profile). L'ordonnance de 1981 prévoyait 30 jours.
- Selon ce même profil, le format des actes varie d'une région à l'autre.

## Rubriques de l'acte PDF

Dans l'ordre du formulaire, en français et en anglais :

1. **En-tête :** République du Cameroun, région, département, arrondissement, centre d'état civil, numéro
2. **Enfant :** nom, prénoms, date de naissance, lieu, sexe
3. **Père :** nom, lieu et date de naissance, domicile, profession, nationalité, document de référence
4. **Mère :** mêmes rubriques
5. **Établissement :** date, déclarant et sa qualité, officier, secrétaire
6. **Signatures :** secrétaire d'état civil à gauche, officier d'état civil à droite

Ajouts de la plateforme : heure de naissance, QR code et filigrane « SPÉCIMEN ». Le filigrane est toujours présent et aucun emblème officiel n'est utilisé.

La signature affichée à l'écran représente une validation. Dans la version 1, l'acte imprimé est signé à la main à la mairie : la signature électronique reste hors périmètre.
