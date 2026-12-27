# Stratégie de déploiement

Le déploiement est un axe majeur du projet, au même titre que le développement.

## Trajectoire

| Palier | Environnement | Ce que je dois savoir démontrer |
|--------|---------------|---------------------------------|
| 1 | Docker Compose | Images multi-stage légères, utilisateur non root, healthchecks |
| 2 | CI/CD GitHub Actions | Tests, build, scan Trivy, SBOM, publication sur GHCR |
| 3 | Kubernetes sur 2 VM | Déploiement complet, réseau, stockage, secrets |
| 4 | Exploitation | GitOps, supervision, sauvegarde, pannes provoquées |
| 5 | AWS EKS | Terraform, OIDC, RDS, S3, maîtrise des coûts |

## Prévu dès le développement

- Configuration par variables d'environnement, aucun secret dans l'image
- Sondes de vie et de disponibilité (Spring Boot Actuator)
- Métriques Prometheus et logs structurés en JSON
- Arrêt propre de l'application
- API sans état local, pour pouvoir lancer plusieurs réplicas
- Stockage des fichiers derrière une interface, compatible S3
- Avant plusieurs copies de l’API : passer du disque au stockage S3, sinon chaque pod garde ses propres fichiers
- Migrations Flyway compatibles avec une mise à jour progressive

## Palier 3 : Kubernetes sur les VM

| Sujet | Choix proposé |
|-------|---------------|
| Installation | kubeadm, préparation des machines avec Ansible |
| Réseau | Calico, avec des NetworkPolicies |
| Entrée HTTP | Gateway API |
| Packaging | Helm |
| PostgreSQL | Opérateur CloudNativePG |
| TLS | cert-manager |
| Sécurité | Pod Security Standards, RBAC, conteneurs non root |

Ces choix seront confirmés au début du palier, selon l'état du cluster et les versions du moment.

## Palier 4 : exploitation

- **GitOps :** Argo CD, Git est la source de vérité
- **Supervision :** Prometheus, Grafana et alertes ; Loki si la mémoire le permet
- **Sauvegarde :** une restauration réellement testée, pas seulement une sauvegarde
- **Pannes provoquées :** pod supprimé, nœud arrêté, mauvaise version déployée puis annulée, base indisponible. Chaque exercice est documenté dans un journal à part, le post-mortem restant réservé aux problèmes non provoqués

## État des machines virtuelles

Relevé dans VirtualBox le 2026-12-27, machines éteintes :

- 1 master et 1 worker, 2 processeurs et 4 Go de mémoire chacun
- Une carte NAT et une carte réseau privé hôte par machine

### Limites

- **Mémoire :** le PC a 15,6 Go. Les 2 machines en prennent 8 : Docker Desktop devra être arrêté pendant leur utilisation, et la pile de supervision devra rester légère.
- **Disponibilité :** avec un seul worker, l'arrêt de ce nœud coupe l'application. Ce n'est pas de la haute disponibilité, et il faut savoir le dire.
- **Système :** VirtualBox indique Ubuntu 24.10, version qui n'est plus maintenue. À vérifier dans les machines, puis passer à une version LTS si c'est confirmé.

## Palier 5 : AWS EKS

- Terraform : VPC, EKS, RDS PostgreSQL, S3, ECR
- GitHub Actions vers AWS par OIDC, sans clé permanente
- Droits AWS par pod, sans clé dans le cluster
- **Coût :** EKS est facturé à l'heure même sans trafic. Alerte de budget avant toute création, cluster créé pour la session puis détruit avec `terraform destroy`
