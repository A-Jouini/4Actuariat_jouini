# Captures d'écran à fournir

Toutes les captures doivent être réelles. Ne jamais montrer un jeton ou un mot de passe.
« Faite » : l'image est dans le dossier [captures](captures), avec le numéro indiqué.

## Machine virtuelle

| Capture | Écran ou commande | État |
|---|---|---|
| Connexion à la VM | `vagrant ssh`, puis `docker --version && kubectl version --client && mvn -version` | À faire |

## Jenkins

| Capture | Écran ou commande | État |
|---|---|---|
| PetClinic | Jenkins → `petclinic` → **Lancer un build**, puis **Pipeline Overview** | À faire |
| Projet et branches | http://192.168.33.10:8080/job/4Actuariat_jouini/ | Faite (01) |
| Page de `main` | Même page → `main` | Faite (02) |
| Résumé du build 2 | `main` → `#2` | Faite (03) |
| Étapes vertes avec Docker | `main` → un build → **Open Blue Ocean** | Faite (04) |
| Étape Deploy Kubernetes | Blue Ocean, build 4 ou suivant | À faire |
| Tests et couverture | `main` → un build → **Résultats des tests**, **Coverage** | Faites (05, 06) |
| Pipeline arrêté par le Quality Gate | Blue Ocean, branche `essai-quality-gate`, build 3 | Faite (07) |
| Configuration de SonarQube | **Administrer Jenkins** → **System** → section **SonarQube servers** | À faire |
| Email reçu | La boîte de réception, après un build | À faire |

## SonarQube

| Capture | Écran ou commande | État |
|---|---|---|
| Liste des projets | http://192.168.33.10:9000/projects | Faite (08, à refaire sans la bulle d'aide) |
| Résultats et Quality Gate | Projet → **Summary** → **Overall Code** | Faite (09) |
| Quality Gate en échec | Projet `4Actuariat_jouini_essai` | Faite (10, à refaire sans la bulle d'aide) |
| De 12 problèmes à 0 | Projet → **Activity** | Faite (11) |
| Page des jetons | **My Account** → **Security** (la valeur n'est pas affichée) | Faite (12) |

## Docker Hub et GitHub

| Capture | Écran ou commande | État |
|---|---|---|
| Les deux images | Page **Tags** de chaque image | Faites (13, 14) |
| Le dépôt | https://github.com/A-Jouini/4Actuariat_jouini | Faite (15) |

## Kubernetes

| Capture | Écran ou commande | État |
|---|---|---|
| Application déployée | http://192.168.33.10:30080/entreprises | Faite (22) |
| Objets du projet | `kubectl -n devops get pods,services,pv,pvc` | À faire |
| TP | Chaque étape de [TP_KUBERNETES.md](TP_KUBERNETES.md) | À faire |

## Supervision

| Capture | Écran ou commande | État |
|---|---|---|
| Cibles UP | http://192.168.33.10:9090/targets | Faite (16) |
| Alerte déclenchée | Prometheus → **Alerts**, et http://192.168.33.10:9093 | Faites (17, 18) |
| Une requête PromQL par niveau | Prometheus → **Query** → **Graph** | Faites (19, 20, 21) |
| Tableau de bord Grafana | http://192.168.33.10:3000/d/devops | Faite (23) |
