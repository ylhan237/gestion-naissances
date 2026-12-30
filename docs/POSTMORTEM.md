# Journal post-mortem

Tous les problèmes rencontrés pendant le projet et la façon dont ils ont été résolus. Le plus récent en haut.

## Modèle d'entrée

```
## [2026-12-27] Un dossier se referme juste après son ouverture

- **Étape :** développement (espace mairie)
- **Symptôme :** l'agent tape un nom, clique tout de suite sur le dossier, et se retrouve sur la liste
- **Impact :** aucun en réel, trouvé par les parcours automatiques avant publication
- **Diagnostic :** l'échec ne se produisait pas à chaque essai. Une première correction l'a rendu plus rare sans le supprimer
- **Cause racine :** la recherche attend 300 ms après la frappe avant de partir. Elle modifiait alors l'adresse mémorisée avant le clic, donc celle de la liste
- **Solution :** la recherche part de l'adresse réelle du navigateur au moment où elle se déclenche
- **Prévention :** test automatique qui tape et clique dans le même instant
- **Leçon :** un test qui échoue une fois sur trois n'est pas forcément un mauvais test. Il révèle souvent deux actions en concurrence, et relancer jusqu'à ce que ça passe aurait caché un vrai bug

## [2026-12-27] QR code invisible et en-tête illisible sur téléphone

- **Étape :** développement (site React)
- **Symptôme :** sur l'accueil, le QR code de l'acte d'exemple n'apparaît pas. Sur téléphone, « Se connecter » passe sous le choix de langue
- **Impact :** aucun en réel, repéré sur des captures d'écran avant publication
- **Diagnostic :** les 12 parcours automatiques passaient. Ils contrôlaient les textes et les clics, pas l'apparence
- **Cause racine :** la classe CSS `q` servait à la fois à la question du formulaire et au QR code, qui recevait donc ses marges. Dans l'en-tête, le menu pouvait rétrécir plus que son contenu
- **Solution :** classe `qr` séparée, et menu qui garde toujours sa largeur
- **Prévention :** test automatique de l'en-tête sur ordinateur et téléphone, noms de classes explicites, captures regardées à chaque nouvel écran
- **Leçon :** un test vérifie seulement ce qu'on lui demande. Pour une interface, il faut aussi regarder le résultat

## [AAAA-MM-JJ] Titre court du problème

- **Étape :** développement / Docker / Kubernetes / EKS / CI/CD
- **Symptôme :** ce qui a été observé (message d'erreur exact)
- **Impact :** ce qui était bloqué, et combien de temps
- **Diagnostic :** pistes testées, y compris celles qui n'ont rien donné
- **Cause racine :** la vraie raison du problème
- **Solution :** ce qui a été changé (commande, fichier, commit)
- **Prévention :** ce qui évite que cela se reproduise
- **Leçon :** ce que je peux en dire en entretien
```

---

## [2026-12-30] Le stockage S3 redémarre en boucle

- **Étape :** Kubernetes
- **Symptôme :** `invalid value "tcp://10.96.190.151:8333" for environment variable s3.port`
- **Impact :** aucune pièce jointe possible pendant le premier déploiement
- **Diagnostic :** la même commande marchait dans Docker. La différence venait donc de Kubernetes
- **Cause racine :** Kubernetes ajoute à chaque pod des variables au nom des services. Le service `s3` crée `S3_PORT`, que SeaweedFS lit comme son propre réglage
- **Solution :** `enableServiceLinks: false` sur tous les pods. Le pod en échec a dû être supprimé à la main : un StatefulSet ne remplace pas seul un pod qui n'a jamais été prêt
- **Prévention :** réglage inscrit dans le chart
- **Leçon :** quand un programme marche dans Docker mais pas dans Kubernetes, comparer d'abord ses variables d'environnement

## [2026-12-30] Toutes les copies sur le même nœud

- **Étape :** Kubernetes
- **Symptôme :** après une mise à jour, les 2 copies de l'API et les 2 du site sont sur le même nœud
- **Impact :** la perte de ce nœud aurait coupé l'application, alors qu'elle semblait répartie
- **Cause racine :** la règle de répartition comptait aussi les anciens pods, sur le point de disparaître
- **Solution :** `matchLabelKeys: [pod-template-hash]`, pour ne compter que la nouvelle version
- **Leçon :** avoir deux copies ne suffit pas, il faut regarder où elles tournent

## [2026-12-30] Machines virtuelles inutilisables

- **Étape :** Kubernetes
- **Symptôme :** composants du cluster kubeadm en redémarrage permanent, charge de 37 pour 2 processeurs
- **Impact :** étape bloquée, choix de l'environnement à revoir
- **Diagnostic :** passer de 2 à 4 processeurs a aggravé la situation, et revenir à 2 n'a rien réglé. Le noyau signalait des processeurs figés jusqu'à 103 secondes
- **Cause racine :** Windows utilise déjà la virtualisation pour Docker et sa sécurité. VirtualBox passe alors par un mode de secours, très lent
- **Solution :** cluster `kind` dans Docker, sans modifier Windows
- **Leçon :** des redémarrages en boucle ne viennent pas toujours de Kubernetes. Il faut aussi vérifier la machine en dessous

## [2026-12-29] Un parcours échoue en CI, pas sur le PC

- **Étape :** CI/CD
- **Symptôme :** 1 parcours sur 26 échoue avec `Unexpected end of JSON input`, à la création d'un agent par l'administrateur
- **Impact :** pull request bloquée une seconde fois
- **Diagnostic :** la réponse de l'API était vide, comme pour une session fermée. Tous les tests passaient sur le PC, au même code
- **Cause racine :** changer un mot de passe ferme toutes les sessions du compte, ce qui est voulu. Sur une base neuve, plusieurs tests en parallèle changeaient en même temps le mot de passe provisoire de l'administrateur, et l'un déconnectait l'autre
- **Solution :** le compte administrateur est préparé une seule fois, avant tous les tests
- **Prévention :** aucun test ne modifie plus un compte partagé
- **Leçon :** relancer la CI jusqu'au vert aurait marché, sans rien régler. Des tests en parallèle ne doivent pas modifier la même donnée

## [2026-12-29] Première CI en échec : images vulnérables et scan bloqué

- **Étape :** CI/CD
- **Symptôme :** Trivy trouve des failles graves dans les deux images, dont 5 critiques dans celle du site. Le scan du dépôt s'arrête sur `429 Too Many Requests`
- **Impact :** pull request bloquée, aucune image publiée
- **Diagnostic :** aucune faille dans les bibliothèques Java. Toutes viennent des paquets Alpine et de nginx, avec un correctif déjà disponible. Le 429 vient de Maven Central, que Trivy interroge pour lire `pom.xml`
- **Cause racine :** une image officielle n'est pas reconstruite à chaque correctif d'Alpine. Et un scan de secrets n'a pas besoin de contacter Maven, mais il le faisait
- **Solution :** paquets mis à jour pendant la construction, image du site refaite sur Alpine avec nginx seul, scan du dépôt avec `--offline-scan`
- **Prévention :** la date du jour fait partie de la construction en CI. Sans elle, le cache aurait gardé les anciens paquets, et la correction n'aurait plus eu d'effet après quelques semaines
- **Leçon :** une image officielle récente peut contenir des failles déjà corrigées. Moins il y a de composants dans une image, moins il y a de failles à suivre

## [2026-12-27] Libellés superposés sur l'acte PDF

- **Étape :** développement (acte PDF)
- **Symptôme :** sur trois lignes du bas, le libellé anglais passe sous la valeur et devient illisible
- **Impact :** aucun en réel, vu avant publication. Les 10 tests de l'acte passaient
- **Diagnostic :** les tests lisent le texte du PDF. Le texte était complet, seule sa position était fausse. Le défaut n'est apparu qu'en regardant la page
- **Cause racine :** la colonne des libellés a une largeur fixe, et rien ne vérifiait que le libellé y tenait
- **Solution :** l'anglais passe à la ligne quand il risque de toucher la valeur
- **Prévention :** ouvrir le PDF après chaque changement de mise en page, y compris avec des textes très longs
- **Leçon :** un test automatique vérifie ce qu'on lui demande. Pour un document, il faut aussi le regarder

## [2026-12-27] Heure de naissance décalée d'une heure

- **Étape :** développement (déclarations)
- **Symptôme :** une naissance à 06:30 est enregistrée à 05:30
- **Impact :** aucun en réel, trouvé par un test. En production, l'heure aurait été fausse dans la base
- **Diagnostic :** le test lit la valeur directement en SQL. En repassant par l'API, l'erreur pouvait se compenser et rester invisible
- **Cause racine :** `hibernate.jdbc.time_zone: UTC` convertit aussi les heures sans fuseau, comme l'heure de naissance
- **Solution :** réglage retiré. Les dates techniques sont en `TIMESTAMPTZ`, qui gère déjà le fuseau
- **Prévention :** test conservé, exécuté sur un PC à l'heure de Paris et avec Java réglé sur UTC
- **Leçon :** une heure de naissance est une donnée d'état civil, pas un instant technique. Vérifier ce que contient la base, pas seulement ce que renvoie l'application

## [2026-12-27] E-mail en clair dans les logs

- **Étape :** développement (connexion)
- **Symptôme :** une inscription avec un e-mail déjà utilisé écrit `Key (lower(email::text))=(...) already exists` dans les logs
- **Impact :** aucun en réel, repéré en relisant les logs de test avant publication
- **Diagnostic :** tous les tests passaient. Le message venait du pilote PostgreSQL, repris par Hibernate
- **Cause racine :** PostgreSQL joint à ses erreurs la valeur refusée, et le pilote la transmet par défaut
- **Solution :** `logServerErrorDetail: false` dans la configuration de la connexion à la base
- **Prévention :** relire les logs des cas d'erreur, pas seulement le résultat des tests
- **Leçon :** des tests verts ne disent rien de ce que l'application écrit dans ses logs

## [2026-12-27] Métriques Prometheus introuvables pendant les tests

- **Étape :** développement (back-end)
- **Symptôme :** `/actuator/prometheus` répond 404 dans le test, alors que les sondes répondent 200
- **Impact :** construction en échec, 1 test sur 17
- **Diagnostic :** le port et les sondes fonctionnaient, seule l'adresse des métriques manquait
- **Cause racine :** `@SpringBootTest` désactive l'export des métriques par défaut
- **Solution :** `management.prometheus.metrics.export.enabled=true` dans la configuration de test
- **Prévention :** test automatique conservé, et vérification sur l'application réellement lancée
- **Leçon :** l'environnement de test n'est pas identique à l'exécution réelle, il faut contrôler les deux

## [2026-12-27] Défilement saccadé sur l'accueil de la maquette

- **Étape :** développement (maquette)
- **Symptôme :** la page d'accueil ne paraît pas fluide au défilement
- **Impact :** maquette non validée, une correction nécessaire avant de passer au back-end
- **Diagnostic :** mesure du temps de chaque image avec un processeur ralenti 4 fois. Médiane de 6 ms : le code n'était pas lent. Les changements de la page pendant le défilement ont ensuite été suivis
- **Cause racine :** des effets concurrents du défilement. L'acte se redressait selon la position de la page, les signatures déjà visibles s'effaçaient puis se redessinaient, et le panneau des étapes était détruit et recréé à chaque étape
- **Solution :** animation de l'acte jouée une seule fois au chargement, signatures masquées jusqu'à leur tracé unique, quatre panneaux chargés d'avance avec un simple fondu, suppression des effets liés à la souris
- **Prévention :** test automatique à la molette. Il vérifie que l'acte ne se décale pas, qu'aucun élément n'est recréé et que les signatures ne disparaissent jamais
- **Leçon :** une page peut avoir de bons temps de calcul et sembler saccadée. Il faut mesurer ce que l'utilisateur voit, pas seulement la vitesse du code
