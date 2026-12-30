# Observabilité

## Lancer

Après l'installation de l'application (`11-kubernetes.md`) :

1. `bash deploy/observabilite/installer.sh`
2. `kubectl -n supervision port-forward svc/supervision-grafana 3300:80`
3. Ouvrir `http://localhost:3300/d/naissances`, utilisateur `admin`

Mot de passe : `kubectl -n supervision get secret grafana-admin -o jsonpath='{.data.mot-de-passe}' | base64 -d`

Alertes reçues par e-mail : `kubectl -n supervision port-forward svc/courrier 8025:8025`, puis `http://localhost:8025`

## Les outils

| Outil | Rôle |
|---|---|
| Prometheus | Relève les mesures et déclenche les alertes |
| Sonde (blackbox-exporter) | Visite le site et l'API toutes les 30 secondes, en passant par l'entrée HTTPS |
| Alertmanager | Regroupe les alertes et envoie un e-mail |
| Courrier (Mailpit) | Boîte de réception de test : rien ne sort du cluster |
| Alloy et Loki | Collectent les logs de l'application et les gardent 3 jours |
| Grafana | Affiche les mesures et les logs |

## Ce qui est mesuré

- **Technique :** trafic, erreurs, temps de réponse, mémoire, connexions à la base
- **Métier :** actions réussies sur les déclarations, dont les actes établis. Uniquement des nombres, aucune donnée personnelle
- **Objectif de service :** le site et l'API répondent à un visiteur 99,5 % du temps. La mesure vient de la sonde, donc elle reste juste quand l'API est arrêtée
- **Logs :** le code de vérification d'un acte est masqué avant l'enregistrement, car il permet de consulter l'acte

## Que faire quand une alerte part

### ServiceInjoignable

La sonde n'obtient plus de réponse, ou ne fonctionne plus.

1. Regarder si `BaseIndisponible` ou `ApiIndisponible` est active : c'est alors la cause
2. `kubectl -n naissances get pods` : vérifier `entree-nginx` et `site`
3. `kubectl -n supervision logs deploy/sonde`

### ApiIndisponible

Aucune copie de l'API n'est prête.

1. `kubectl -n naissances get pods` : si `BaseIndisponible` est aussi active, commencer par elle
2. `kubectl -n naissances describe pod -l app.kubernetes.io/name=api` : image introuvable, mémoire, sonde
3. `kubectl -n naissances logs deploy/api --previous`
4. Après une mise à jour récente : `helm -n naissances rollback naissances`

### BaseIndisponible

L'API sort d'elle-même du trafic et revient seule quand la base répond. Ne pas la redémarrer.

1. `kubectl -n naissances get cluster base` : état donné par l'opérateur
2. `kubectl -n naissances logs base-1` : disque plein, mémoire
3. Ne jamais supprimer le volume : il contient l'état civil

### TropDErreurs

1. Dans Grafana, repérer le début des erreurs et le comparer à la dernière mise à jour
2. `kubectl -n naissances logs deploy/api | grep '"level":"ERROR"'`
3. Si une mise à jour en est la cause : retour arrière

### ApiLente

1. Dans Grafana, regarder les connexions à la base « en attente »
2. S'il y en a, la base est le frein. Sinon, regarder la mémoire des pods

### RedemarragesEnBoucle

1. `kubectl -n naissances describe pod <pod>` : `OOMKilled` veut dire que la mémoire manque
2. `kubectl -n naissances logs <pod> --previous`

## Vérifié le 2026-12-30

- **Base arrêtée volontairement :** un seul e-mail, `BaseIndisponible`, reçu en 2 minutes environ. Les autres alertes sont mises en sourdine, car elles n'en sont que la conséquence
- **Mesure pendant la panne :** la page d'accueil répondait, l'API non. L'indisponibilité était bien comptée
- **Base rétablie :** API revenue en 14 secondes, puis e-mail « résolu »
- **`TropDErreurs`, `ApiLente` et `RedemarragesEnBoucle` :** testées avec `promtool` sur des mesures simulées, pas sur une vraie panne

## Limites

- La sonde tourne dans le cluster : elle ne voit pas une coupure du cluster entier ou d'Internet
- La sonde ne vérifie pas le certificat, car celui de kind vient d'une autorité locale
- Les e-mails arrivent dans une boîte de test. En production, il faut un vrai serveur d'envoi
- Les logs d'accès contiennent les adresses IP, gardées 3 jours
- L'historique des mesures et les e-mails de test sont effacés si leur pod est recréé
- Les traces ne sont pas en place
