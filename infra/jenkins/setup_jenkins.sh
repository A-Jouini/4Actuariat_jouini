#!/usr/bin/env bash
# Installe les plugins Jenkins et applique jenkins.yaml. Peut etre relance sans risque.
# Usage, dans la VM : sudo bash /workspace/infra/jenkins/setup_jenkins.sh
set -euo pipefail
cd "$(dirname "$0")"
[[ $EUID -eq 0 ]] || { echo "A lancer avec sudo." >&2; exit 1; }

PIM_VERSION="2.17.0"
JH=/var/lib/jenkins
pim="/opt/jenkins-plugin-manager-$PIM_VERSION.jar"
if [[ ! -s $pim ]]; then
  url="https://github.com/jenkinsci/plugin-installation-manager-tool/releases/download/$PIM_VERSION/jenkins-plugin-manager-$PIM_VERSION.jar"
  tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
  curl -fsSL --retry 5 "$url" -o "$tmp/pim.jar"
  curl -fsSL --retry 5 "$url.sha256" -o "$tmp/pim.sha256"
  echo "$(awk '{print $1}' "$tmp/pim.sha256")  $tmp/pim.jar" | sha256sum -c -
  install -m 0644 "$tmp/pim.jar" "$pim"
fi

echo "==> Plugins"
java -jar "$pim" --war /usr/share/java/jenkins.war --plugin-file plugins.txt \
  --plugin-download-directory "$JH/plugins"
chown -R jenkins:jenkins "$JH/plugins"

echo "==> Configuration"
install -o jenkins -g jenkins -m 0644 jenkins.yaml "$JH/jenkins.yaml"
mkdir -p /etc/systemd/system/jenkins.service.d
cat > /etc/systemd/system/jenkins.service.d/devops.conf <<CONF
[Service]
Environment="CASC_JENKINS_CONFIG=$JH/jenkins.yaml"
TimeoutStartSec=600
CONF
systemctl daemon-reload
systemctl restart jenkins
curl -s -o /dev/null -w 'Jenkins : HTTP %{http_code}\n' http://localhost:8080/login
