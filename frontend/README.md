# Front-end

Site React 19 en TypeScript, construit avec Vite. Il contient l'accueil, la vérification d'un acte et l'espace parent. Les écrans de la mairie arrivent à l'étape 8.

## Lancer en local

Prérequis : Node.js LTS et l'API démarrée ([README du back-end](../backend/README.md)). Depuis le dossier `frontend/` :

1. `npm ci` installe exactement les versions du fichier `package-lock.json`
2. `npm run dev` ouvre le site sur `http://localhost:5173`

Vite transmet les appels `/api` au port 8080. Le navigateur ne voit donc qu'une seule adresse : pas de CORS, et le cookie de session reste sur le même site. En production, l'Ingress Kubernetes joue ce rôle.

## Commandes

| Commande | Rôle |
|----------|------|
| `npm run build` | Vérifie les types, puis produit des fichiers statiques dans `dist/` |
| `npm test` | Règles du formulaire (Vitest), sans navigateur ni API |
| `npm run e2e` | Parcours complets dans un vrai navigateur (Playwright), sur ordinateur et téléphone |

Les tests Playwright demandent l'API lancée sur une **base jetable**, car ils créent des comptes et des actes. Variables : `ADMIN_EMAIL` et `ADMIN_PASSWORD` (celles de l'API), `E2E_NAVIGATEUR=msedge` pour utiliser Edge au lieu du Chromium de Playwright.

## Organisation

| Fichier | Rôle |
|---------|------|
| `src/api.ts` | Seul endroit qui parle à l'API : jeton CSRF, erreurs |
| `src/formulaire.ts` | Étapes et règles de la déclaration, sans affichage, donc faciles à tester |
| `src/i18n/` | Textes français et anglais. Une traduction oubliée bloque la construction |
| `src/composants/` | Éléments partagés : acte, drapeau, en-tête, champs |
| `src/pages/` | Une page par adresse |

## Choix techniques

| Choix | Raison |
|-------|--------|
| Le brouillon est enregistré par l'API à chaque étape | Il se retrouve sur un autre appareil, et rien de personnel ne reste sur un téléphone partagé |
| Les règles sont vérifiées ici et dans l'API | Ici pour guider le parent, dans l'API pour la sécurité |
| Photos réduites avant l'envoi | Envoi plus rapide sur un réseau mobile, et la position GPS est retirée |
| CSS simple, sans bibliothèque de composants | La maquette validée était déjà en CSS : la reprendre évite une réécriture et des dépendances |
