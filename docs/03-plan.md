# Plan de travail

## Étapes

- [x] 0. Cadrage et modèle de données
- [x] 1. Installer les outils : Git, GitHub CLI, JDK 21, Node.js LTS, Docker Desktop
- [x] 2. Créer le dépôt Git et faire le premier push sur GitHub (documentation seule)
- [x] 2 bis. Direction artistique et maquette de 3 écrans, à valider avant tout code (`04-design.md`)
- [x] 3. Back-end : squelette Spring Boot, PostgreSQL dans Docker, migrations Flyway
- [x] 4. Back-end : connexion et rôles (`06-connexion.md`)
- [x] 5. Back-end : déclarations, pièces jointes, changements de statut, historique (`07-declarations.md`)
- [x] 6. Back-end : validation par l’officier, acte PDF, numérotation, QR code (`08-actes.md`)
- [x] 7. Front-end React : accueil, vérification et espace parent (`../frontend/README.md`)
- [x] 8. Front-end React : espaces agent, officier et admin
- [x] 9. Dockerfiles et Docker Compose (`09-docker.md`)
- [ ] 10. CI/CD avec GitHub Actions : tests, build, scan Trivy
- [ ] 11. Déploiement sur le cluster Kubernetes (2 machines virtuelles)
- [ ] 12. Exploitation : GitOps, supervision, sauvegarde et restauration, pannes provoquées
- [ ] 13. Migration vers AWS EKS avec Terraform

Les étapes 9 à 13 sont détaillées dans `05-deploiement.md`.

Les tests s'écrivent à chaque étape, pas à la fin. Chaque problème notable va dans `POSTMORTEM.md`.

## Organisation du dépôt

```
gestion-naissances/
├── backend/     # Spring Boot
├── frontend/    # React
├── deploy/      # Kubernetes, Terraform
└── docs/
```

Un seul dépôt pour tout le projet : plus simple à présenter et à faire évoluer.

## Règles Git

- `main` reste toujours fonctionnelle
- Une branche par fonctionnalité : `feature/authentification`, `feature/declaration`, etc.
- Fusion dans `main` par pull request
- Messages de commit clairs : `feat:`, `fix:`, `docs:`, `test:`, `chore:`
