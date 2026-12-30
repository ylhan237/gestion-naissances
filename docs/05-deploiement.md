# Stratégie de déploiement

Le déploiement est un axe majeur du projet, au même titre que le développement.

## Trajectoire

| Palier | Environnement | Ce que je dois savoir démontrer |
|--------|---------------|---------------------------------|
| 1 | Docker Compose | Images multi-stage légères, utilisateur non root, healthchecks |
| 2 | CI/CD GitHub Actions | Tests, build, scan Trivy, SBOM, publication sur GHCR |
| 3 | Kubernetes local | Déploiement complet, réseau, stockage, secrets |
| 4 | Observabilité et exploitation | Métriques, logs, alertes, GitOps, sauvegarde, pannes provoquées |
| 5 | AWS EKS | Terraform, OIDC, RDS, S3, coûts mesurés (FinOps) |
| 6 | Assistant d'incident | Une IA utile, limitée à la lecture, sans donnée personnelle |

## Prévu dès le développement

- Configuration par variables d'environnement, aucun secret dans l'image
- Sondes de vie et de disponibilité (Spring Boot Actuator)
- Métriques Prometheus et logs structurés en JSON
- Arrêt propre de l'application
- API sans état local, pour pouvoir lancer plusieurs réplicas
- Stockage des fichiers derrière une interface, compatible S3
- Avant plusieurs copies de l’API : passer du disque au stockage S3, sinon chaque pod garde ses propres fichiers
- Migrations Flyway compatibles avec une mise à jour progressive

## Palier 3 : Kubernetes local

Réalisé avec `kind`, voir `11-kubernetes.md`. Le tableau ci-dessous est le choix de départ, prévu pour les machines virtuelles.

| Sujet | Choix proposé |
|-------|---------------|
| Installation | kubeadm, préparation des machines avec Ansible |
| Réseau | Calico, avec des NetworkPolicies |
| Entrée HTTP | Gateway API |
| Packaging | Helm |
| PostgreSQL | Opérateur CloudNativePG |
| TLS | cert-manager |
| Sécurité | Pod Security Standards, RBAC, conteneurs non root |
| Secrets | Chiffrés dans Git ou lus depuis un coffre, à choisir |
| Pièces jointes | Stockage compatible S3, avant plusieurs copies de l'API |

Ces choix seront confirmés au début du palier, selon l'état du cluster et les versions du moment.

## Palier 4 : observabilité et exploitation

L'observabilité vient en premier : une panne provoquée ne sert à rien si on ne la voit pas.

- **GitOps :** Argo CD, Git est la source de vérité
- **Métriques :** Prometheus et Grafana. Trafic, erreurs, latence, ressources, et chiffres métier comme les actes signés
- **Logs :** Loki, à partir des logs JSON déjà écrits par l'API
- **Alertes :** peu d'alertes, chacune reliée à une procédure à suivre
- **Objectifs de service :** par exemple 99,5 % de requêtes réussies, mesurés dans Grafana
- **Traces :** OpenTelemetry et Tempo, seulement si la mémoire mesurée le permet
- **Charge :** test de charge, mise à jour sans coupure et retour arrière
- **Sauvegarde :** une restauration réellement testée, pas seulement une sauvegarde
- **Pannes provoquées :** pod supprimé, nœud arrêté, mauvaise version déployée puis annulée, base indisponible. Chaque exercice est documenté dans un journal à part, le post-mortem restant réservé aux problèmes non provoqués

## État des machines virtuelles

Abandonnées le 2026-12-30 : instables à côté de la virtualisation de Windows. L'explication est dans `POSTMORTEM.md`.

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
- **FinOps :** coût estimé dans chaque pull request Terraform, ressources ajustées aux mesures, coût réel de la démonstration noté

## Palier 6 : assistant d'incident

- Quand une alerte part, il lit les logs et les métriques, puis propose une cause probable
- Il n'a que des droits de lecture : une personne décide et agit
- Les données personnelles sont masquées avant tout envoi au modèle
- Il est évalué sur les pannes provoquées au palier 4, dont la vraie cause est connue
