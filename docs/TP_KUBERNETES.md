# TP Kubernetes : fiche à compléter par Aziz

À faire dans la VM, cluster démarré (`bash /workspace/infra/stack.sh start k8s`).
Taper chaque commande soi-même, lire le résultat, puis écrire la réponse avec ses propres mots.
Ce TP utilise le namespace `tp`, séparé du projet.

Connexion, depuis PowerShell dans le dossier `infra` : `vagrant ssh`

## 1. Le cluster

```bash
kubectl get nodes
kubectl create namespace tp
```

Combien y a-t-il de nœuds, et dans quel état ?

> Réponse :

## 2. Un premier Deployment

```bash
kubectl -n tp create deployment webapp --image=nginx:1.30.9-alpine
kubectl -n tp get deployments
kubectl -n tp get pods
```

Quel est le nom complet du pod ? D'où vient la fin de ce nom ?

> Réponse :

## 3. Examiner le pod

```bash
kubectl -n tp describe deployment webapp
kubectl -n tp describe pod -l app=webapp
kubectl -n tp logs deployment/webapp
```

Dans la partie `Events` du pod, quelles sont les étapes entre sa création et son démarrage ?

> Réponse :

## 4. Rendre le site accessible

```bash
kubectl -n tp expose deployment webapp --type=NodePort --port=80
kubectl -n tp get service webapp
curl "$(minikube -n tp service webapp --url)"
```

Quel port a été attribué ? Pourquoi un NodePort est-il entre 30000 et 32767 ?

> Réponse :

## 5. Changer l'échelle

```bash
kubectl -n tp scale deployment webapp --replicas=3
kubectl -n tp get pods -o wide
```

Combien de pods y a-t-il maintenant ? Ont-ils la même adresse IP ?

> Réponse :

## 6. Supprimer un pod

```bash
kubectl -n tp delete pod "$(kubectl -n tp get pods -l app=webapp -o jsonpath='{.items[0].metadata.name}')"
kubectl -n tp get pods
```

Que s'est-il passé, et quel objet Kubernetes en est responsable ?

> Réponse :

## 7. Nettoyer

```bash
kubectl delete namespace tp
```

Le projet (`kubectl -n devops get pods`) a-t-il été touché ? Pourquoi ?

> Réponse :
