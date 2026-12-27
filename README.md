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
   Le pipeline ne voit pas les identifiants personnels d'un utilisateur.

Ensuite, chaque commit envoyé sur GitHub lance le pipeline en 2 minutes au plus.

Mot de passe Jenkins perdu : `sudo bash /workspace/infra/jenkins/reset_password.sh`

L'avancement détaillé est dans [PROGRESS.md](PROGRESS.md), les explications dans [docs/GUIDE_ETUDE.md](docs/GUIDE_ETUDE.md).
