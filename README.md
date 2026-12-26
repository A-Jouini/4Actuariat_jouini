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

L'avancement détaillé est dans [PROGRESS.md](PROGRESS.md), les explications dans [docs/GUIDE_ETUDE.md](docs/GUIDE_ETUDE.md).
