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

### declaration

- Suivi : `id`, `reference` (unique), `statut`, `canal` (EN_LIGNE, GUICHET), `saisie_par_id`, `version`, `cree_le`, `soumise_le`
- Déclarant : `declarant_nom`, `declarant_prenoms`, `declarant_qualite` (PERE, MERE, AUTRE), `declarant_telephone`
- Enfant : `enfant_nom`, `enfant_prenoms`, `enfant_sexe`, `date_naissance`, `heure_naissance`, `lieu_naissance`, `etablissement_sante`

### parent

`id`, `declaration_id`, `type` (PERE, MERE), `nom`, `prenoms`, `date_naissance`, `lieu_naissance`, `nationalite`, `profession`, `domicile`, `numero_piece_identite`

Contrainte : un seul père et une seule mère par déclaration. Mère obligatoire, père facultatif.

### piece_jointe

`id`, `declaration_id`, `type` (CERTIFICAT_NAISSANCE, PIECE_IDENTITE_PERE, PIECE_IDENTITE_MERE, AUTRE), `nom_fichier`, `type_mime`, `taille`, `sha256`, `cle_stockage`, `ajoutee_le`

### acte_naissance

`id`, `declaration_id` (unique), `annee`, `numero_ordre`, `officier_id`, `etabli_le`, `contenu` (JSONB), `jeton_verification` (unique), `pdf_cle_stockage`, `pdf_sha256`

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
- Un parent ne voit que ses propres déclarations
- La page publique du QR code affiche un minimum : acte authentique ou non, numéro, date d'établissement
- Le délai de déclaration est un paramètre de configuration (90 jours par défaut). Hors délai, la plateforme bloque la soumission et oriente vers la mairie

## Cadre légal : ce qui est vérifié ou non

| Point | État |
|-------|------|
| Registres d'état civil non communicables au public pendant 100 ans, intégrité des documents électroniques à garantir | Lu dans la loi n° 2024/001 du 24 juillet 2024 sur les archives (articles 19 et 22) |
| Délai de déclaration de 90 jours, jugement au-delà | Sources secondaires concordantes sur la loi récente, mais d'autres citent 30 ou 60 jours. Texte officiel non lu |
| Mentions obligatoires de l'acte | Aucun modèle officiel trouvé en ligne. Rubriques générales retenues, voir ci-dessous |

## Rubriques de l'acte PDF

Rubriques générales choisies pour la démonstration. Elles ne reproduisent pas le formulaire officiel camerounais.

- **En-tête :** centre d'état civil, numéro de l'acte, mention « Démonstration, sans valeur légale »
- **Enfant :** nom, prénoms, sexe, date et heure de naissance, lieu de naissance
- **Père :** nom, prénoms, date et lieu de naissance, nationalité, profession, domicile
- **Mère :** nom, prénoms, date et lieu de naissance, nationalité, profession, domicile
- **Déclarant :** nom, prénoms, qualité
- **Établissement :** date, nom de l'officier d'état civil, signature, QR code
