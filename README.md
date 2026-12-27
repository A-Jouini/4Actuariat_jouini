# Projet DevOps : chaîne CI/CD pour une application Spring Boot + Angular

Projet individuel d'Aziz Jouini, classe 4Actuariat, ESPRIT.

L'application (gestion d'entreprises, d'équipes et de projets) est fournie par l'enseignant :
[Alaa-Rami/DevOps-AppGestionDesProjets](https://github.com/Alaa-Rami/DevOps-AppGestionDesProjets).
Le travail de ce dépôt porte sur la chaîne d'intégration, de livraison et de supervision continues autour d'elle.

## Vue d'ensemble

```mermaid
flowchart LR
    dev[Commit] --> gh[GitHub]
    gh -->|vérifié toutes les 2 min| j
    subgraph vm [VM Ubuntu 192.168.33.10]
        j[Jenkins<br>build et tests] --> s[SonarQube<br>Quality Gate]
        s -->|accepté| d[Images Docker]
        k[Kubernetes<br>frontend, 2 backends, MySQL]
        p[Prometheus] --> g[Grafana]
        p --> a[Alertmanager]
        p -.->|mesures| j
        p -.->|mesures| k
    end
    d --> h[Docker Hub]
    h --> k
```

| Dossier | Contenu |
|---|---|
| `backend`, `frontend` | L'application, ses tests et ses `Dockerfile` |
| `Jenkinsfile` | Les étapes du pipeline |
| `k8s` | Les fichiers Kubernetes |
| `infra` | La VM, Jenkins, SonarQube, l'accès au cluster et la supervision |
| `docs` | Le guide d'étude, le TP Kubernetes et la liste des captures |

## Démarrer la machine virtuelle

Prérequis : VirtualBox 7.2, Vagrant 2.4.9, Git, environ 13 Go de mémoire libre et 40 Go de disque.
Sous Windows, cloner le dépôt dans un chemin court, par exemple `C:\devops`.

```powershell
cd infra
vagrant up
```

Jenkins répond ensuite sur http://192.168.33.10:8080.
Pour un PC avec moins de mémoire : `$env:VM_RAM = "6144"` avant `vagrant up`.

Si la VM se fige plusieurs minutes, vérifier que `nproc` affiche un processeur de moins que ceux donnés à la VM :
le dernier est réservé à VirtualBox pour contourner un [bug connu](https://github.com/VirtualBox/virtualbox/issues/1003).

## Lancer l'application avec Docker Compose

Dans la VM (`vagrant ssh`) :

```bash
cd /workspace
cp .env.example .env      # la première fois, puis remplacer les mots de passe
docker compose build
bash infra/stack.sh start app
```

| Service | Adresse |
|---|---|
| Site web | http://192.168.33.10:8081 |
| Adminer (consulter la base) | http://192.168.33.10:8082 |
| API du backend | http://192.168.33.10:8089 |

`bash infra/stack.sh stop app` arrête tout sans perdre les données. `docker compose down -v` les supprime.
Si le démarrage échoue avec « condition "service_healthy" not met », relancer la commande `start`.

## Lancer la chaîne CI/CD (Jenkins et SonarQube)

Dans la VM :

```bash
bash /workspace/infra/stack.sh start ci
sudo bash /workspace/infra/jenkins/setup_jenkins.sh   # la première fois : plugins et configuration
```

| Service | Adresse |
|---|---|
| Jenkins | http://192.168.33.10:8080 |
| SonarQube | http://192.168.33.10:9000 |

À faire une seule fois, à la main, car ces étapes contiennent des secrets :

1. **Jenkins** : créer le compte administrateur.
2. **SonarQube** : changer le mot de passe `admin`.
3. **SonarQube**, Administration → Configuration → General Settings → Security → Webhooks : ajouter `192.168.33.10`
   aux adresses autorisées et enregistrer. Sinon, SonarQube refuse un webhook vers une adresse privée.
4. **SonarQube**, Administration → Configuration → Webhooks : créer `http://192.168.33.10:8080/sonarqube-webhook/`.
5. **Jenkins**, [identifiants System](http://192.168.33.10:8080/manage/credentials/store/system/domain/_/) :
   ajouter `sonar-token` (Secret text) et `dockerhub` (Username with password, avec un jeton Docker Hub).
   Le fichier `kubeconfig` est expliqué plus bas, dans « Déployer sur Kubernetes ».
   Le pipeline ne voit pas les identifiants personnels d'un utilisateur.

Ensuite, chaque commit envoyé sur GitHub lance le pipeline en 2 minutes au plus.

Mot de passe Jenkins perdu : `sudo bash /workspace/infra/jenkins/reset_password.sh`

## Déployer sur Kubernetes

Dans la VM :

```bash
bash /workspace/infra/stack.sh start k8s
```

Cette commande crée ou redémarre le cluster Minikube, puis écrit `~/k8s-access/jenkins-kubeconfig.yaml`.
La première fois, ajouter ce fichier dans les [identifiants System](http://192.168.33.10:8080/manage/credentials/store/system/domain/_/)
de Jenkins : type **Secret file**, ID `kubeconfig`. Si le cluster est supprimé puis recréé, il faut remplacer ce fichier.

Ensuite, chaque commit validé sur `main` est déployé automatiquement.

| Service | Adresse |
|---|---|
| Site web | http://192.168.33.10:30080 |
| API du backend | http://192.168.33.10:30081 |

Le premier démarrage de MySQL prend plusieurs minutes. État des pods : `kubectl -n devops get pods`.

Les valeurs des fichiers `Secret` (`root123`, `spring123`) sont des valeurs de TP, sans usage réel.
**base64 est un encodage, pas un chiffrement** : n'importe qui peut les lire.

## Surveiller avec Prometheus et Grafana

Démarrer d'abord le cluster (`start k8s`), puis, dans la VM :

```bash
cd /workspace/infra/monitoring
cp .env.example .env      # la première fois, puis choisir le mot de passe de Grafana
bash /workspace/infra/stack.sh start monitoring
```

| Service | Adresse |
|---|---|
| Grafana (compte `admin`) | http://192.168.33.10:3000/d/devops |
| Prometheus | http://192.168.33.10:9090/targets |
| Alertmanager | http://192.168.33.10:9093 |
| Node Exporter | http://192.168.33.10:9100/metrics |

## Démarrer seulement une partie (peu de mémoire)

`bash /workspace/infra/stack.sh start|stop <groupe>`, avec les groupes `app`, `ci`, `k8s` et `monitoring`.
`status` affiche ce qui tourne et la mémoire libre. Ne pas lancer `app` et `k8s` ensemble : c'est la même application.

## Emails

Jenkins envoie un email à la fin de chaque pipeline, réussi ou non. L'adresse sert d'expéditeur et de destinataire.
Dans les identifiants System, ajouter `smtp` (Username with password) : l'adresse Gmail et un **mot de passe d'application**
Google, jamais le mot de passe du compte. Pour un autre fournisseur, changer le serveur dans `infra/jenkins/jenkins.yaml`.

## Dépannage

| Problème | Solution |
|---|---|
| Tout est très lent, ou la VM semble arrêtée | Brancher le PC et désactiver sa mise en veille : la VM s'arrête quand le PC dort |
| Une page ne répond pas | `bash /workspace/infra/stack.sh status`, puis démarrer le groupe concerné |
| Après un redémarrage du PC | `vagrant up`, puis `start ci`, `start k8s` et `start monitoring`, un par un |
| Le pipeline échoue avec « Could not find credentials » | L'identifiant manque, ou il est dans l'espace personnel au lieu de **System** |
| Le pipeline attend au Quality Gate | Vérifier le webhook de SonarQube et l'adresse autorisée |
| Un pod ne démarre pas | `kubectl -n devops describe pod <nom>` puis `kubectl -n devops logs <nom>` |
| « Deploy Kubernetes » échoue avec « Unauthorized » | Le cluster a été recréé : remplacer le fichier `kubeconfig` dans Jenkins |
| L'alerte processeur part pendant un build | Normal : un build utilise beaucoup de processeur |
| Mémoire insuffisante | Arrêter un groupe : `bash /workspace/infra/stack.sh stop monitoring` |

L'avancement détaillé est dans [PROGRESS.md](PROGRESS.md), les explications dans [docs/GUIDE_ETUDE.md](docs/GUIDE_ETUDE.md),
le TP dans [docs/TP_KUBERNETES.md](docs/TP_KUBERNETES.md) et les captures dans [docs/CAPTURES.md](docs/CAPTURES.md).
