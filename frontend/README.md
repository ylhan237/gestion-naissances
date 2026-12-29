# Front-end

Site React 19 en TypeScript, construit avec Vite. Il contient l'accueil, la vérification d'un acte, l'espace parent et l'espace mairie.

## Lancer en local

Prérequis : Node.js LTS et l'API démarrée ([README du back-end](../backend/README.md)). Depuis le dossier `frontend/` :

1. `npm ci` installe exactement les versions du fichier `package-lock.json`
2. `npm run dev` ouvre le site sur `http://localhost:5173`

Vite transmet les appels `/api` au port 8080, ou à l'adresse donnée par `API_URL`. Le navigateur ne voit donc qu'une seule adresse : pas de CORS, et le cookie de session reste sur le même site. Avec Docker Compose, nginx joue ce rôle, et la Gateway le fera dans Kubernetes.

## Qui voit quoi

| Rôle | Écrans |
|------|--------|
| Parent | Ses déclarations, l'assistant de saisie |
| Agent | Files de dossiers, comparaison avec les documents, saisie au guichet, registre |
| Officier | Dossiers à signer, décision, registre |
| Administrateur | Comptes : création, rôle, désactivation, mot de passe provisoire |

Le premier administrateur vient de `ADMIN_EMAIL` et `ADMIN_PASSWORD`, dans `backend/.env`. Il crée ensuite les comptes de l'agent et de l'officier.

Le site masque ce qui n'est pas permis, mais c'est l'API qui refuse : cacher un bouton ne protège rien.

## Commandes

| Commande | Rôle |
|----------|------|
| `npm run build` | Vérifie les types, puis produit des fichiers statiques dans `dist/` |
| `npm test` | Règles du formulaire (Vitest), sans navigateur ni API |
| `npm run e2e` | Parcours complets dans un vrai navigateur (Playwright), sur ordinateur et téléphone |

Pour tester les conteneurs, donner leur adresse dans `E2E_URL` et `API_URL`.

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
| Les boutons d'un dossier viennent de l'API (`actions`) | Les règles du circuit n'existent qu'à un seul endroit |
| La recherche et la file sont dans l'adresse | Le bouton Retour et un lien partagé retrouvent la même liste |
| CSS simple, sans bibliothèque de composants | La maquette validée était déjà en CSS : la reprendre évite une réécriture et des dépendances |
