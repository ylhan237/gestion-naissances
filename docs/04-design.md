# Direction artistique

Direction choisie le 2026-12-27 : institutionnel moderne, avec une identité camerounaise. À confirmer sur maquette avant tout code.

## Idée directrice

La clarté d'un service public moderne, et une signature visuelle inspirée du **ndop**, l'étoffe indigo et blanche à motifs géométriques des Grassfields, dans l'ouest du Cameroun. Son bleu profond convient aussi à une institution.

Les motifs sont des créations géométriques originales. Aucun blason, sceau ou logo officiel n'est utilisé : le site ne doit pas passer pour un service de l'État.

## Couleurs

| Rôle | Couleur | Contraste sur le fond |
|------|---------|-----------------------|
| Fond | `#F6F8FC` | |
| Texte (encre) | `#151A33` | 16,1 |
| Principale (indigo ndop) | `#24307A` | 11,1 |
| Validation (vert forêt) | `#0B6B4F` | 6,1 |
| Rejet et alerte (latérite) | `#A63D25` | 6,0 |
| Accent (jaune soleil) | `#F2B632` | 1,7 : jamais en texte sur fond clair |

Seuil visé : 4,5 pour le texte courant (WCAG AA). Un statut est toujours indiqué par un texte, jamais par la couleur seule.

## Trois niveaux d'intensité

| Espace | Ambiance | Animation |
|--------|----------|-----------|
| Accueil public | Spectaculaire : grand motif ndop animé, typographie forte | Riche |
| Espace parent | Simple et rassurant : une question à la fois | Transitions courtes |
| Espace mairie | Dense et efficace : tableaux, filtres, clavier | Presque aucune |

## Contraintes

- Conception mobile d'abord, à partir de 360 px de large
- Objectif : contenu principal de l'accueil affiché en moins de 2,5 s sur un mobile en 4G lente simulée
- Pas de vidéo automatique ni de 3D lourde : motifs en SVG
- Polices hébergées avec le site
- Respect de `prefers-reduced-motion`, navigation au clavier

## Bilingue

- Français et anglais, français par défaut, choix mémorisé
- Aucun texte écrit en dur dans les composants
- L'API renvoie des codes d'erreur, le front-end les traduit
- L'acte PDF affiche ses rubriques dans les deux langues

## Stack front-end

React, TypeScript, Vite, Tailwind CSS, shadcn/ui, Motion, TanStack Query, react-i18next.

## Signature : un motif par prénom

Chaque lettre du prénom choisit un dessin géométrique. L'étoffe obtenue suit l'enfant de l'accueil au dossier de la mairie. C'est un repère visuel, pas un identifiant : deux enfants de même prénom ont le même motif.

Typographies : Familjen Grotesk pour les titres, Atkinson Hyperlegible Next, conçue pour la lisibilité, pour le texte.

## Maquette à valider

Fichier : `maquette/index.html`. La maquette charge ses polices depuis Google Fonts, le vrai site les hébergera.

1. Accueil
2. Formulaire de déclaration, sur mobile
3. Tableau de bord de l'agent
