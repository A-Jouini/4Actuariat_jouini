#!/usr/bin/env bash
# Demarre ou arrete un groupe de services, pour ne pas tout lancer en meme temps.
# Usage, dans la VM : bash /workspace/infra/stack.sh start|stop|status [app|ci|k8s|monitoring]
set -euo pipefail
cd "$(dirname "$0")/.."

action=${1:-status}
group=${2:-}

case "$action:$group" in
  start:app) docker compose up -d --wait --wait-timeout 300 ;;
  stop:app)  docker compose down ;;               # le volume de donnees est conserve
  start:ci)
    sudo systemctl start jenkins
    docker compose -f infra/sonarqube/docker-compose.yml up -d --wait --wait-timeout 400
    ;;
  stop:ci)
    docker compose -f infra/sonarqube/docker-compose.yml down
    sudo systemctl stop jenkins
    ;;
  # Minikube garde le cluster et ses donnees quand il est arrete
  start:k8s) bash infra/k8s/setup_k8s.sh ;;
  stop:k8s)  minikube stop ;;
  start:monitoring) K8S_ACCESS_DIR="$HOME/k8s-access" docker compose -f infra/monitoring/docker-compose.yml up -d ;;
  stop:monitoring)  K8S_ACCESS_DIR="$HOME/k8s-access" docker compose -f infra/monitoring/docker-compose.yml down ;;
  status:*)
    echo "jenkins : $(systemctl is-active jenkins || true)"
    docker ps --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'
    free -m
    ;;
  *) echo "Usage : $0 start|stop|status [app|ci|k8s|monitoring]" >&2; exit 1 ;;
esac
