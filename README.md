# Projet DevOps : chaîne CI/CD pour une application Spring Boot + Angular

Projet individuel d'Aziz Jouini, classe 4Actuariat, ESPRIT.

L'application (gestion d'entreprises, d'équipes et de projets) est fournie par l'enseignant :
[Alaa-Rami/DevOps-AppGestionDesProjets](https://github.com/Alaa-Rami/DevOps-AppGestionDesProjets).
Le travail de ce dépôt porte sur la chaîne d'intégration, de livraison et de supervision continues autour d'elle.

## Démarrer la machine virtuelle

Prérequis : VirtualBox 7.2, Vagrant 2.4.9, Git.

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

L'avancement détaillé est dans [PROGRESS.md](PROGRESS.md), les explications dans [docs/GUIDE_ETUDE.md](docs/GUIDE_ETUDE.md).
