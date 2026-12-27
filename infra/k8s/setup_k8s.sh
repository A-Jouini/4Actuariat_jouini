#!/usr/bin/env bash
# Demarre Minikube et prepare les acces de Jenkins et de Prometheus. Peut etre relance sans risque.
# Usage, dans la VM, sans sudo : bash /workspace/infra/k8s/setup_k8s.sh
set -euo pipefail
cd "$(dirname "$0")/../.."
[[ $EUID -ne 0 ]] || { echo "A lancer sans sudo." >&2; exit 1; }

# Juste apres le demarrage de la VM, Docker peut etre trop occupe pour repondre a Minikube
for _ in $(seq 30); do
  timeout 5 docker version > /dev/null 2>&1 && break
  sleep 5
done

# Kubernetes 1.37 : version la plus recente prise en charge par Minikube 1.39.
# Les ports publies et l'adresse (utilisee par Prometheus) sont fixes a la creation du cluster.
minikube start --driver=docker --kubernetes-version=v1.37.0 --static-ip=192.168.49.2 \
  --cpus=3 --memory=3072 --ports=30080:30080,30081:30081

kubectl apply -f k8s/namespace.yaml -f infra/k8s/access.yaml

# Fichiers d'acces, hors du depot Git
out="$HOME/k8s-access"
install -d -m 700 "$out"
umask 077
server=$(kubectl config view --minify -o jsonpath='{.clusters[0].cluster.server}')
for _ in $(seq 20); do
  [[ -n $(kubectl -n devops get secret jenkins-token -o jsonpath='{.data.token}') &&
     -n $(kubectl -n devops get secret prometheus-token -o jsonpath='{.data.token}') ]] && break
  sleep 1
done
secret() { kubectl -n devops get secret "$1" -o jsonpath="{.data.$2}" | base64 -d; }
secret jenkins-token 'ca\.crt' > "$out/ca.crt"
secret prometheus-token token > "$out/prometheus-token"
# Lisibles par l'utilisateur du conteneur Prometheus ; le dossier, lui, reste ferme (700)
chmod 644 "$out/ca.crt" "$out/prometheus-token"

cfg="$out/jenkins-kubeconfig.yaml"; rm -f "$cfg"
k() { kubectl --kubeconfig "$cfg" config "$@" > /dev/null; }
k set-cluster minikube --server="$server" --certificate-authority="$out/ca.crt" --embed-certs=true
k set-credentials jenkins --token="$(secret jenkins-token token)"
k set-context devops --cluster=minikube --user=jenkins --namespace=devops
k use-context devops

kubectl --kubeconfig "$cfg" get deployments > /dev/null
echo "Cluster pret. Fichier a donner a Jenkins (secret file, ID kubeconfig) : $cfg"
