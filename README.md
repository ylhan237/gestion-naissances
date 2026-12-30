# Gestion des naissances

Plateforme de déclaration et de gestion des naissances pour une mairie au Cameroun. Le parent prépare sa déclaration en ligne, la mairie la contrôle et la valide, puis l'acte est généré en PDF avec un QR code de vérification.

> Projet de démonstration : données fictives uniquement, les actes générés n'ont aucune valeur légale.

## État

En cours : l'application est complète, du parent à l'officier. Elle se lance en une commande avec Docker Compose. Elle se déploie sur Kubernetes avec Helm, et la CI publie des images signées. Prometheus, Grafana et Loki la surveillent, avec des alertes par e-mail. Prochaine étape : l'exploitation. Avancement détaillé dans le [plan de travail](docs/03-plan.md).

## Stack prévue

| Couche | Technologies |
|--------|--------------|
| Back-end | Java 21, Spring Boot, PostgreSQL, Flyway |
| Front-end | React, TypeScript, Vite, TanStack Query, Playwright |
| CI/CD | GitHub Actions, Trivy, GHCR |
| Observabilité | Prometheus, Grafana, Loki |
| Déploiement | Docker, Kubernetes, puis AWS EKS avec Terraform |

## Documentation

- [Tout lancer avec Docker](docs/09-docker.md)
- [Lancer le back-end](backend/README.md)
- [Lancer le site](frontend/README.md)
- [Cadrage](docs/01-cadrage.md)
- [Modèle de données](docs/02-modele-donnees.md)
- [Plan de travail](docs/03-plan.md)
- [Direction artistique](docs/04-design.md)
- [Maquette cliquable](docs/maquette/index.html), à ouvrir dans un navigateur après téléchargement
- [Stratégie de déploiement](docs/05-deploiement.md)
- [Intégration continue](docs/10-ci.md)
- [Déploiement sur Kubernetes](docs/11-kubernetes.md)
- [Connexion et rôles](docs/06-connexion.md)
- [Déclarations de naissance](docs/07-declarations.md)
- [Acte de naissance](docs/08-actes.md), avec un [exemple en PDF](docs/exemple-acte.pdf)
- [Journal post-mortem](docs/POSTMORTEM.md)
