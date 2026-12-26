#!/usr/bin/env bash
# Demarre ou arrete un groupe de services, pour ne pas tout lancer en meme temps.
# Usage, dans la VM : bash /workspace/infra/stack.sh start|stop|status [app|ci]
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
  status:*)
    echo "jenkins : $(systemctl is-active jenkins || true)"
    docker ps --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'
    free -m
    ;;
  *) echo "Usage : $0 start|stop|status [app|ci]" >&2; exit 1 ;;
esac
