# Guide d'étude

Ce guide explique chaque partie de la chaîne et prépare aux questions de la validation.
Il est complété à chaque phase.

## L'idée générale en une minute

Un développeur modifie le code et l'envoie sur GitHub. À partir de là, tout doit être automatique :
construire l'application, la tester, vérifier sa qualité, l'emballer, la publier, la déployer, puis la surveiller.

- **Intégration continue (CI)** : à chaque modification, le code est construit et testé automatiquement.
- **Livraison continue (CD)** : le résultat validé devient un livrable prêt à être déployé.
- **Supervision continue** : on mesure en permanence l'état de l'application et des serveurs.

## Phase 1 : la machine virtuelle

**VirtualBox** simule un ordinateur complet à l'intérieur de Windows. **Vagrant** pilote VirtualBox
à partir d'un fichier texte, le `Vagrantfile`. Notre VM est une Ubuntu 22.04, d'adresse `192.168.33.10`.

### Questions possibles

**Quelle est la différence entre VirtualBox et Vagrant, et pourquoi garder le `Vagrantfile` dans Git ?**
VirtualBox fait tourner la machine virtuelle ; Vagrant la crée et la configure automatiquement.
Le `Vagrantfile` décrit la machine (système, mémoire, adresse IP). Dans Git, il permet à n'importe qui
de recréer la même machine avec `vagrant up`, et garde l'historique des changements.
C'est le principe de l'« infrastructure as code ».

**Le script d'installation est idempotent. Qu'est-ce que cela veut dire ?**
On peut le lancer une ou dix fois : le résultat final est le même. Au deuxième passage, il constate que
tout est déjà installé et ne casse rien. C'est utile pour reprendre après une panne ou mettre à jour la machine.

**Pourquoi l'utilisateur `jenkins` est-il dans le groupe `docker` ?**
Jenkins doit construire et publier des images Docker. Or seuls `root` et les membres du groupe `docker`
peuvent commander Docker. Sans ce groupe, l'étape Docker échoue avec « permission denied ».
Attention : ce groupe donne en pratique des droits équivalents à `root` sur la machine.

## Phase 2 : l'application et ses tests

L'application a trois parties :

| Partie | Technologie | Rôle |
|---|---|---|
| Frontend | Angular | Les pages affichées dans le navigateur |
| Backend | Spring Boot (Java) | L'API REST : reçoit les demandes et applique les règles |
| Base de données | MySQL | Conserve les données |

### Ce que nous avons corrigé

1. **Adresses fixes.** Le frontend appelait `http://localhost:8080`, ce qui ne marche que sur le PC du développeur.
   Il appelle maintenant `/api/...` : le serveur web transmettra ces demandes au backend.
2. **Identifiant inconnu.** L'application plantait (`NullPointerException`). Elle répond maintenant 404, « introuvable ».
3. **Perte de données.** Modifier une équipe effaçait ses projets. Un test vérifie désormais qu'ils sont conservés.
4. **Configuration.** L'adresse et le mot de passe de la base viennent de variables d'environnement.
   Le même livrable fonctionne donc en local, dans Docker et dans Kubernetes.

### Commandes Maven

| Commande | Effet |
|---|---|
| `mvn clean` | Supprime le dossier `target` (anciens résultats) |
| `mvn compile` | Compile le code Java |
| `mvn test` | Compile puis lance les tests |
| `mvn package` | Crée le livrable, un fichier `.jar` |
| `mvn verify` | Lance toutes les vérifications |
| `mvn install` | Copie en plus le livrable dans le dépôt local `~/.m2` |

Chaque commande (sauf `clean`) exécute aussi les étapes précédentes : c'est le cycle de vie Maven.

### Questions possibles

**Pourquoi les tests utilisent-ils H2 et non MySQL ?**
H2 est une petite base de données en mémoire. Jenkins peut ainsi lancer les tests sans installer de serveur MySQL,
et chaque exécution part d'une base vide.

**Quelle est la différence entre un test unitaire et un test d'intégration ?**
Le test unitaire vérifie une classe seule ; Mockito remplace ce dont elle dépend par des imitations.
Le test d'intégration démarre l'application entière et vérifie que les parties fonctionnent ensemble.

**À quoi sert JaCoCo ?**
Il mesure la couverture : la part du code exécutée par les tests. SonarQube lira son rapport XML.
Une bonne couverture ne prouve pas que les tests sont bons, mais une couverture faible montre ce qui n'est pas testé.

**À quoi sert Actuator ?**
Il ajoute des adresses de contrôle à l'application : `/actuator/health` (est-elle en bonne santé ?) et
`/actuator/prometheus` (ses mesures, que Prometheus collectera). Les autres adresses restent fermées par sécurité.

## Phase 3 : Docker

**Docker emballe une application avec tout ce dont elle a besoin**, pour qu'elle fonctionne de la même façon partout.

| Mot | Sens |
|---|---|
| Image | Le paquet prêt à l'emploi, qui ne change pas |
| Conteneur | Une image en cours d'exécution |
| `Dockerfile` | La recette pour fabriquer une image |
| Volume | Un espace de stockage qui survit aux conteneurs |
| Docker Hub | Le site où l'on publie les images |
| Docker Compose | L'outil qui lance plusieurs conteneurs ensemble, décrits dans `docker-compose.yml` |

### Nos quatre conteneurs

| Conteneur | Rôle |
|---|---|
| `mysql` | La base de données, invisible depuis l'extérieur |
| `backend` | L'API Spring Boot |
| `frontend` | nginx, qui sert le site et transmet `/api/...` au backend |
| `adminer` | Une page web pour consulter la base |

Chemin d'une demande : navigateur → nginx (8081) → `/api/entreprise/all` → backend → MySQL.

### Questions possibles

**Quelle est la différence entre un conteneur et une machine virtuelle ?**
Une VM contient un système d'exploitation complet : elle est lourde et lente à démarrer. Un conteneur partage
le noyau du système hôte : il est léger et démarre vite. Ici, nos conteneurs tournent dans une VM.

**Qu'est-ce qu'un Dockerfile multi-étapes ?**
La première étape construit l'application avec Maven ou Node. La seconde ne garde que le résultat.
L'image finale est plus petite et contient moins d'outils utilisables par un attaquant.

**Pourquoi copier `pom.xml` avant le code source ?**
Docker garde chaque étape en cache. Tant que `pom.xml` ne change pas, les dépendances ne sont pas retéléchargées.

**Que deviennent les données si on supprime le conteneur MySQL ?**
Elles restent dans le volume `mysql_data`. Nous l'avons vérifié avec `docker compose down` puis `up`.

**`depends_on` suffit-il pour attendre la base ?**
Seul, il attend que le conteneur soit lancé, pas que MySQL soit prêt. Nous ajoutons des `healthcheck` et
la condition `service_healthy` : le backend démarre quand MySQL répond vraiment.

**Comment le backend trouve-t-il la base ?**
Compose crée un réseau privé où chaque service est joignable par son nom, ici `mysql:3306`.

**Où sont les mots de passe ?**
Dans le fichier `.env`, ignoré par Git. Seul le modèle `.env.example` est publié.

**Pourquoi le backend ne tourne-t-il pas en `root` ?**
Si un attaquant prend le contrôle de l'application, il a moins de droits.

## Phase 4 : Jenkins, SonarQube et Docker Hub

**Jenkins** est le chef d'orchestre. Il surveille GitHub et, à chaque commit, exécute les étapes décrites dans
le `Jenkinsfile`. **SonarQube** lit le code sans l'exécuter et signale bugs, failles et code difficile à maintenir.

### Les étapes du pipeline

| Étape | Ce qu'elle fait |
|---|---|
| Checkout | Récupère le code depuis GitHub |
| Build | Compile le backend avec Maven |
| Tests + JaCoCo | Lance les tests du backend et mesure la couverture |
| Frontend | Installe, teste et construit le site Angular |
| SonarQube | Envoie le code et la couverture à SonarQube |
| Quality Gate | Attend le verdict ; s'il est mauvais, le pipeline s'arrête ici |
| Package | Crée le livrable `.jar` et l'archive dans Jenkins |
| Images Docker | Construit les deux images, avec le numéro du build et `latest` |
| Docker Hub | Publie les deux images |
| Deploy Kubernetes | Met les nouvelles images en service (phase 5) |

Les trois dernières étapes ne tournent que sur la branche `main`.

### Les sept réponses SonarQube

| Mesure | Avant (build 1) | Après (build 2) |
|---|---|---|
| Quality Gate | Passed | Passed |
| Bugs | 0 | 0 |
| Vulnérabilités | 12 | 0 |
| Code smells | 0 | 0 |
| Couverture | 64,3 % | 77,8 % |
| Duplication | 0 % | 0 % |
| Dette technique | 0 min | 0 min |

SonarQube analyse seulement le backend. Le frontend est testé et construit, mais pas analysé.

**Les 12 vulnérabilités avaient deux causes :**

1. **CORS ouvert à tous (4).** `@CrossOrigin("*")` autorisait n'importe quel site à appeler l'API depuis le navigateur
   d'un visiteur. Nous l'avons retiré : le site et l'API ont la même adresse grâce à nginx.
2. **Entités exposées (8).** Les requêtes remplissaient directement les objets de la base. Un ajout contenant un `id`
   existant écrasait l'enregistrement. Les requêtes passent maintenant par des **DTO**, de petits objets qui ne contiennent
   que les champs autorisés, et l'`id` envoyé lors d'un ajout est ignoré.

### Les conditions du Quality Gate « Sonar way »

Elles portent sur le **nouveau code** : aucun nouveau problème, au moins 80 % de couverture, au plus 3 % de duplication
et tous les points sensibles (*security hotspots*) relus.

### Questions possibles

**Quelle est la différence entre Continuous Delivery et Continuous Deployment ?**
Avec la livraison continue (Delivery), le livrable validé est prêt à être déployé, mais une personne décide du moment.
Avec le déploiement continu (Deployment), il est mis en service automatiquement.

**Qu'est-ce qu'un Quality Gate ?**
Une liste de conditions que le code doit respecter. SonarQube calcule le résultat, puis prévient Jenkins
par un **webhook** (un appel HTTP automatique). Si une condition échoue, rien n'est publié.

**Comment Jenkins sait-il qu'il y a un nouveau commit ?**
Il interroge GitHub toutes les 2 minutes. GitHub ne peut pas appeler notre VM, car elle n'est pas visible depuis Internet.

**Où sont les jetons de SonarQube et de Docker Hub ?**
Dans les *credentials* de Jenkins, chiffrés. Le `Jenkinsfile` ne contient que leur identifiant (`sonar-token`, `dockerhub`)
et Jenkins masque leur valeur dans les journaux. Il faut les ranger dans l'espace **System** :
le pipeline ne lit pas l'espace personnel d'un utilisateur.

**Pourquoi un jeton et non le mot de passe du compte ?**
Un jeton a des droits limités et une date d'expiration, et on peut le révoquer sans changer le mot de passe.

**Pourquoi publier deux étiquettes (tags) par image ?**
Le numéro du build désigne une version précise, à laquelle on peut revenir. `latest` désigne la plus récente et change à chaque build.

**Pourquoi le `Jenkinsfile` est-il dans Git ?**
Le pipeline évolue avec le code, son historique est gardé et on peut le recréer sur un autre Jenkins.

**Pourquoi le premier build a-t-il réussi le Quality Gate avec 12 vulnérabilités ?**
Le Quality Gate juge le nouveau code. À la première analyse, il n'y a rien à comparer : aucune condition n'est vérifiée.
Les problèmes existants restent visibles dans SonarQube, et c'est à nous de les corriger.

**Pourquoi la couverture globale peut-elle rester sous 80 % ?**
Le seuil de 80 % s'applique au nouveau code, pas à tout le projet. Le nouveau code du build 2 est couvert à 100 %.

**Comment avez-vous prouvé que le Quality Gate bloque un mauvais code ?**
Sur une branche d'essai, nous avons envoyé du code volontairement mauvais. SonarQube a trouvé 3 nouveaux problèmes,
le Quality Gate est passé en échec et Jenkins a sauté les étapes Package, Images Docker et Docker Hub : rien n'a été publié.

**Quelles sont les limites du Quality Gate ?**
Nous en avons rencontré deux pendant l'essai :
- SonarQube date chaque ligne par son commit. Notre premier mauvais commit datait d'avant l'analyse de référence de la
  branche : il a été considéré comme de l'ancien code et n'a pas été bloqué. Le suivant, fait après, l'a été.
- Les conditions de couverture et de duplication sont ignorées quand il y a moins de 20 nouvelles lignes à couvrir.
  C'est la condition « aucun nouveau problème » qui a bloqué notre essai.

## Phase 5 : Kubernetes

**Kubernetes fait tourner des conteneurs et les maintient dans l'état demandé.** On décrit ce que l'on veut
(« deux copies du backend ») dans des fichiers YAML ; Kubernetes s'en occupe, y compris après une panne.
**Minikube** crée un petit cluster d'une seule machine, ici dans un conteneur Docker de la VM.

| Objet | Rôle dans le projet |
|---|---|
| Pod | La plus petite unité : un ou plusieurs conteneurs. Il est jetable |
| Deployment | Garde le nombre de pods demandé et gère les mises à jour |
| Service | Une adresse stable devant des pods qui changent |
| ConfigMap | La configuration non secrète (adresse de la base) |
| Secret | Les identifiants |
| PersistentVolume (PV) | L'espace de stockage, ici `/data/mysql` |
| PersistentVolumeClaim (PVC) | La demande de stockage faite par MySQL |
| Namespace | Un espace séparé dans le cluster, ici `devops` |

Chemin d'une demande : navigateur → `192.168.33.10:30080` → pod frontend → `spring-service` → un des deux pods Spring
→ `mysql-service` → MySQL.

### Le déploiement continu

L'étape **Deploy Kubernetes** remplace `latest` par le numéro du build, applique les fichiers, puis attend avec
`kubectl rollout status` que les nouveaux pods soient prêts. S'ils ne le sont pas à temps, le pipeline échoue.

### Commandes utiles

| Commande | Effet |
|---|---|
| `kubectl -n devops get pods` | Liste les pods |
| `kubectl -n devops describe pod <nom>` | Détails et événements d'un pod |
| `kubectl -n devops logs <nom>` | Journal d'un pod |
| `kubectl -n devops rollout undo deployment/spring` | Revient à la version précédente |

### Questions possibles

**Quelle est la différence entre ClusterIP et NodePort ?**
ClusterIP n'est joignable que dans le cluster : c'est le choix pour MySQL. NodePort ouvre un port vers l'extérieur :
30080 pour le site et 30081 pour l'API.

**Que se passe-t-il si un pod du backend est supprimé ?**
Le Deployment constate qu'il en manque un et le recrée. Pendant ce temps, l'autre pod répond.

**Pourquoi les données survivent-elles à la suppression du pod MySQL ?**
Elles sont dans le PersistentVolume, pas dans le pod. Le nouveau pod retrouve le même volume.

**Pourquoi la même `storageClassName` sur le PV et le PVC ?**
C'est ce qui les associe. Sans `manual` des deux côtés, Minikube créerait automatiquement un autre volume.

**Pourquoi la stratégie `Recreate` pour MySQL ?**
Deux serveurs MySQL ne doivent pas écrire dans les mêmes fichiers. L'ancien pod est arrêté avant de démarrer le nouveau.
Le backend utilise au contraire une mise à jour progressive (*rolling update*) : un nouveau pod doit être prêt
avant l'arrêt d'un ancien.

**À quoi servent les trois sondes (probes) ?**
`startupProbe` laisse le temps de démarrer. `readinessProbe` décide si le pod reçoit des demandes.
`livenessProbe` redémarre le conteneur s'il ne répond plus.

**Quelle est la différence entre `requests` et `limits` ?**
`requests` est la ressource réservée au pod, `limits` le maximum qu'il peut utiliser.

**Les Secrets Kubernetes sont-ils chiffrés ?**
Non. base64 est un encodage que tout le monde peut inverser, pas un chiffrement. Les valeurs de ce projet
(`root123`, `spring123`) sont des valeurs de TP. En entreprise, on ne les mettrait pas dans Git.

**Jenkins est-il administrateur du cluster ?**
Non. Il utilise un compte de service limité au namespace `devops` : il peut déployer, mais pas supprimer de pods
ni lire les secrets des autres namespaces. C'est le principe du moindre privilège.

## Phase 6 : la supervision continue

| Outil | Rôle |
|---|---|
| Node Exporter | Publie les mesures de la VM (processeur, mémoire, disque) |
| Prometheus | Va chercher les mesures toutes les 15 secondes, les conserve et évalue les règles d'alerte |
| Grafana | Affiche les mesures dans un tableau de bord |
| Alertmanager | Reçoit les alertes de Prometheus, les regroupe et choisit à qui les envoyer |

### Les trois niveaux surveillés

| Niveau | Cible Prometheus | Exemple de requête PromQL |
|---|---|---|
| Infrastructure | `vm` (Node Exporter, port 9100) | `100 * (1 - avg(rate(node_cpu_seconds_total{job="vm", mode="idle"}[1m])))` |
| Chaîne CI/CD | `jenkins` (`/prometheus/`) | `default_jenkins_builds_total_build_count_total` |
| Application | `spring` (`/actuator/prometheus`) | `sum by (instance) (rate(http_server_requests_seconds_count{job="spring"}[1m]))` |

1. La première donne le pourcentage de processeur utilisé : 100 % moins le temps passé à ne rien faire (`idle`).
2. La deuxième donne le nombre de builds de chaque branche.
3. La troisième donne le nombre de demandes HTTP par seconde, pour chaque pod.

### Les alertes

| Alerte | Condition |
|---|---|
| `CpuVmElevee` | Processeur de la VM au-dessus de 80 % pendant 2 minutes |
| `JenkinsSansExecuteur` | Aucun exécuteur Jenkins libre pendant 5 minutes |
| `SpringErreurs5xx` | Plus de 5 % de réponses en erreur 5xx, calculé sur 5 minutes |

Une alerte passe par trois états : *inactive*, puis *pending* (la condition est vraie, mais pas depuis assez longtemps),
puis *firing* (envoyée à Alertmanager). Pour déclencher la première exprès, dans la VM :

```bash
for i in 1 2 3 4; do nice -n 19 timeout 240 yes > /dev/null & done
```

Pour provoquer de vraies erreurs 5xx, arrêter la base avec `kubectl -n devops scale deployment/mysql --replicas=0`,
utiliser le site, puis la relancer avec `--replicas=1`.

### Questions possibles

**Prometheus fonctionne en « pull ». Qu'est-ce que cela veut dire ?**
C'est Prometheus qui va lire les mesures de chaque cible. Une cible qui ne répond plus apparaît tout de suite `DOWN`.

**Quelle est la différence entre Prometheus et Grafana ?**
Prometheus collecte et stocke les mesures. Grafana les affiche, mais ne stocke pas de mesures.

**Pourquoi utiliser `rate()` ?**
Un compteur ne fait qu'augmenter : 1 000 demandes depuis le démarrage dit peu de chose. `rate()` calcule la vitesse
par seconde sur une période récente.

**Pourquoi attendre 2 minutes avant d'alerter ?**
Un pic court est normal, par exemple pendant un build. L'alerte ne part que si la situation dure.

**Il y a deux pods Spring. Pourquoi ne pas lire les mesures sur le port 30081 ?**
Chaque lecture tomberait sur l'un ou l'autre pod et les compteurs feraient des sauts. Prometheus demande donc la liste
des pods à Kubernetes et lit chaque pod séparément, avec un compte qui a seulement le droit de lire.

**Comment le tableau de bord Grafana est-il créé ?**
À partir d'un fichier JSON du dépôt (*provisioning*). Il réapparaît donc à l'identique sur une nouvelle installation.

## Phase 7 : les notifications

À la fin de chaque pipeline, Jenkins envoie un email de réussite ou d'échec avec un lien vers le build.

**Pourquoi Jenkins interroge-t-il GitHub au lieu de recevoir un webhook ?**
Un webhook est immédiat, mais GitHub doit pouvoir joindre Jenkins. Notre VM n'est pas visible depuis Internet :
il faudrait un tunnel (ngrok, par exemple), qui exposerait Jenkins. Vérifier toutes les 2 minutes est plus lent, mais plus sûr.

**Pourquoi un mot de passe d'application ?**
Il ne sert qu'à envoyer des emails et peut être révoqué seul. Le vrai mot de passe du compte n'est jamais donné à Jenkins.

## Avant la validation

1. Brancher le PC et désactiver sa mise en veille : la VM s'arrête quand le PC dort.
2. Démarrer la VM (`vagrant up`), puis les groupes `ci`, `k8s` et `monitoring`. Prévoir 15 minutes.
3. Vérifier que toutes les cibles sont UP dans Prometheus.
4. Démonstration : modifier un texte du site, faire un commit, suivre le pipeline (environ 13 minutes), puis recharger le site.
5. Montrer le pipeline rouge de la branche `essai-quality-gate`.
6. Supprimer un pod du backend et montrer qu'il revient.
