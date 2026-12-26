# Plan de travail

## Étapes

- [x] 0. Cadrage et modèle de données
- [x] 1. Installer les outils : Git, GitHub CLI, JDK 21, Node.js LTS, Docker Desktop
- [x] 2. Créer le dépôt Git et faire le premier push sur GitHub (documentation seule)
- [ ] 3. Back-end : squelette Spring Boot, PostgreSQL dans Docker, migrations Flyway
- [ ] 4. Back-end : connexion et rôles
- [ ] 5. Back-end : déclarations, pièces jointes, changements de statut, historique
- [ ] 6. Back-end : acte PDF, numérotation, QR code
- [ ] 7. Front-end React : espace parent
- [ ] 8. Front-end React : espaces agent, officier et admin
- [ ] 9. Dockerfiles et Docker Compose
- [ ] 10. CI/CD avec GitHub Actions : tests, build, scan Trivy
- [ ] 11. Déploiement sur le cluster Kubernetes (2 machines virtuelles)
- [ ] 12. Migration vers AWS EKS avec Terraform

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
