# Direction artistique

Version 2, du 2026-12-27, à confirmer sur la maquette. La première version (illustration et motif calculé à partir du prénom) a été abandonnée : le motif qui changeait à chaque lettre ressemblait à un bug.

## Idée directrice

**L'acte se remplit sous les yeux du parent.** Chaque réponse s'écrit en direct sur l'acte de naissance, et la vue se rapproche de la partie concernée. Le parent comprend ce qu'il fait et voit ses erreurs avant l'envoi.

L'identité camerounaise passe par des motifs géométriques originaux inspirés du **ndop**, l'étoffe indigo et blanche des Grassfields, utilisés en fond discret et fixe. Le **drapeau du Cameroun** figure sur l'accueil, dans l'en-tête du site et en haut de l'acte. Un bandeau sur chaque page et le filigrane SPÉCIMEN rappellent que la commune est fictive. Ni armoiries ni sceau officiel.

## Couleurs

| Rôle | Couleur |
|------|---------|
| Fond | `#FFFFFF` et `#EEF0FB` |
| Texte | `#0B1030` |
| Principale (indigo vif) | `#2A35C9` |
| Fonds sombres | `#0D1240` |
| Accent et action | `#FFC83D`, jamais en texte sur fond clair |
| Validation | `#0A7A55` |
| Rejet et erreur | `#B93620` |

Contraste visé : 4,5 pour le texte courant (WCAG AA). Un statut est toujours écrit, jamais indiqué par la couleur seule.

Typographie : Host Grotesk pour tout le site.

## Mouvement

| Moment | Animation |
|--------|-----------|
| Accueil | L'acte se redresse et s'écrit au chargement. Les deux signatures se tracent une seule fois, à leur arrivée à l'écran |
| Étapes | Fondu entre quatre panneaux déjà chargés |
| Déclaration | Questions qui glissent, vue qui suit la saisie sur l'acte |
| Mairie | Presque rien, sauf la signature de l'officier |

Règles :

- Pendant une saisie, seule la ligne concernée de l'acte change.
- Le défilement reste celui du navigateur : aucun élément n'est déplacé, déformé ou recréé en fonction de la position de la page.

## Contraintes

- Utilisable dès 360 px de large
- Objectif : contenu principal de l'accueil affiché en moins de 2,5 s sur un mobile en 4G lente simulée
- Pas de vidéo automatique ni de moteur 3D
- Polices hébergées avec le site (la maquette utilise Google Fonts)
- Respect de `prefers-reduced-motion`, navigation au clavier
- Brouillon enregistré par l'API, rien de personnel dans le navigateur : un téléphone est souvent partagé, et la déclaration contient des numéros de pièces d'identité

## Bilingue

- Français et anglais, français par défaut
- Aucun texte écrit en dur dans les composants
- L'API renvoie des codes d'erreur, le front-end les traduit
- L'acte affiche ses rubriques dans les deux langues

## Stack front-end

React, TypeScript, Vite, TanStack Query, react-i18next. Tailwind CSS, shadcn/ui et Motion étaient prévus, mais la maquette validée fonctionnait déjà en CSS simple : ils auraient ajouté du travail et des dépendances sans rien changer à l'écran.

## Maquette

Fichier : `maquette/index.html`, conservé comme trace de la validation. Le site réel est dans `frontend/`. Accueil, déclaration, espace mairie avec les rôles secrétaire et officier.
