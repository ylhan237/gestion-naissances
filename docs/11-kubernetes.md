# Déploiement sur Kubernetes

## Lancer

Prérequis : Docker démarré, `kind`, `kubectl`, `helm` et `openssl`. Prévoir 3 Go de mémoire libre. Depuis la racine du dépôt, dans Git Bash :

1. `kind create cluster --config deploy/kind/cluster.yaml`
2. `bash deploy/kind/installer.sh`, ou `INSTANCES_BASE=1 bash deploy/kind/installer.sh` si la mémoire manque
3. Ouvrir `https://localhost:8443`. Le certificat est local, donc le navigateur affiche un avertissement

Mot de passe provisoire du premier administrateur :

`kubectl -n naissances get secret naissances-admin -o jsonpath='{.data.mot-de-passe}' | base64 -d`

Tout supprimer, données comprises : `kind delete cluster --name naissances`

## Ce qui tourne

| Élément | Rôle |
|---------|------|
| NGINX Gateway Fabric | Entrée HTTPS. `/api` va à l'API, le reste au site |
| cert-manager | Crée et renouvelle le certificat |
| API et site | 2 copies de chaque, une par nœud |
| CloudNativePG | PostgreSQL géré par un opérateur, avec une copie de secours si `INSTANCES_BASE` vaut 2 |
| SeaweedFS | Pièces jointes et actes, compatible S3. Remplacé par S3 sur AWS |

## Choix techniques

| Choix | Raison |
|-------|--------|
| `kind` au lieu des 2 machines virtuelles | VirtualBox, à côté de la virtualisation de Windows, figeait les processeurs jusqu'à 103 secondes |
| Fichiers dans S3 | Avec un disque par pod, un document envoyé à une copie serait introuvable depuis l'autre |
| SeaweedFS plutôt que MinIO | Le dépôt de MinIO est archivé, donc plus maintenu |
| Tout le réseau interdit par défaut | Un site compromis ne peut joindre ni la base, ni les fichiers, ni Internet |
| Pod Security `restricted` | Le cluster refuse lui-même un conteneur root |
| Pas de limite de processeur | Elle ralentirait le démarrage de Java |
| La base n'est pas supprimée avec le chart | Une désinstallation ne doit pas effacer l'état civil |

## Vérifié le 2026-12-30, avec une seule base

- 26 parcours Playwright en HTTPS sur le cluster
- Accès interdits réellement bloqués : site vers base, S3, API et Internet, API vers Internet
- Mise à jour de l'API et du site, puis perte d'un pod de l'API : aucune requête en échec
- Pods de la base et de S3 supprimés : pièces et actes toujours présents

## Limites

- Les 3 nœuds sont sur le même PC : ce n'est pas de la haute disponibilité
- S3 a une seule copie, et la bascule vers une deuxième base n'est pas encore testée
- Les secrets sont créés par le script. Ils ne sont ni dans Git, ni sauvegardés
