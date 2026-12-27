#!/usr/bin/env bash
# Installe les outils de la chaine CI/CD sur Ubuntu 22.04.
# Idempotent : peut etre relance sans risque (sudo bash install_devops_tools.sh).
set -euo pipefail
trap 'echo "ECHEC ligne $LINENO : $BASH_COMMAND" >&2' ERR

# --- Versions figees -------------------------------------------------------
JENKINS_VERSION="2.580.3"
DOCKER_VERSION="5:29.10.2-1~ubuntu.22.04~jammy"
COMPOSE_VERSION="5.8.1-1~ubuntu.22.04~jammy"
CONTAINERD_VERSION="2.4.3-1~ubuntu.22.04~jammy"
MAVEN_VERSION="3.9.16"
KUBECTL_VERSION="v1.38.0"
MINIKUBE_VERSION="v1.39.0"

[[ $EUID -eq 0 ]] || { echo "A lancer avec sudo." >&2; exit 1; }
export DEBIAN_FRONTEND=noninteractive

log() { printf '\n==> %s\n' "$*"; }
apt_get() { apt-get -o DPkg::Lock::Timeout=300 "$@"; }
fetch() { curl -fsSL --retry 5 --retry-delay 3 --retry-connrefused "$1" -o "$2"; }

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

# --- Processeur reserve aux minuteries de VirtualBox (voir Vagrantfile) ------
# VM_CPUS est transmis par Vagrant. Linux n'utilise que les VM_CPUS premiers processeurs.
if [[ -n ${VM_CPUS:-} ]]; then
  log "Processeurs utilises par Linux : $VM_CPUS"
  cfg=/etc/default/grub.d/99-devops-cpus.cfg
  line="GRUB_CMDLINE_LINUX_DEFAULT=\"\$GRUB_CMDLINE_LINUX_DEFAULT nr_cpus=$VM_CPUS\""
  if [[ $(cat "$cfg" 2>/dev/null) != "$line" ]]; then
    mkdir -p "$(dirname "$cfg")"
    echo "$line" > "$cfg"
    update-grub                      # effet permanent, au prochain demarrage
  fi
  online="/sys/devices/system/cpu/cpu$VM_CPUS/online"
  if [[ -e $online && $(cat "$online") == 1 ]]; then echo 0 > "$online"; fi   # effet immediat
fi

# --- Disque : la racine utilise tout l'espace disponible -------------------
log "Disque"
root_dev=$(findmnt -no SOURCE /)
if [[ $(lsblk -dno TYPE "$root_dev") == lvm ]]; then
  vg=$(lvs --noheadings -o vg_name "$root_dev" | xargs)
  pv=$(pvs --noheadings -o pv_name -S "vg_name=$vg" | head -n1 | xargs)
  disk="/dev/$(lsblk -no PKNAME "$pv" | head -n1)"
  part=$(cat "/sys/class/block/$(basename "$pv")/partition")
  command -v growpart >/dev/null || { apt_get update -q; apt_get install -yq cloud-guest-utils; }
  growpart "$disk" "$part" || true   # code 1 = deja a la taille maximale
  pvresize "$pv"
  free=$(vgs --noheadings -o vg_free_count "$vg" | xargs)
  if (( free > 0 )); then lvextend -r -l +100%FREE "$root_dev"; fi
fi
df -h /

# --- Noyau : exigences de SonarQube (Elasticsearch) ------------------------
log "Parametres noyau"
cat > /etc/sysctl.d/99-sonarqube.conf <<'CONF'
vm.max_map_count=524288
fs.file-max=2097152
CONF
sysctl -p /etc/sysctl.d/99-sonarqube.conf

# --- Paquets de base et JDK 21 (Java AVANT Jenkins) ------------------------
log "Paquets de base, Git, JDK 21"
apt_get update -q
apt_get install -yq ca-certificates curl gnupg git unzip jq fontconfig openjdk-21-jdk-headless

# --- Depots officiels Docker et Jenkins ------------------------------------
log "Depots Docker et Jenkins"
install -m 0755 -d /etc/apt/keyrings
fetch https://download.docker.com/linux/ubuntu/gpg /etc/apt/keyrings/docker.asc
fetch https://pkg.jenkins.io/debian-stable/jenkins.io-2026.key /etc/apt/keyrings/jenkins-keyring.asc
chmod a+r /etc/apt/keyrings/docker.asc /etc/apt/keyrings/jenkins-keyring.asc
cat > /etc/apt/sources.list.d/docker.sources <<CONF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: jammy
Components: stable
Architectures: amd64
Signed-By: /etc/apt/keyrings/docker.asc
CONF
echo "deb [signed-by=/etc/apt/keyrings/jenkins-keyring.asc] https://pkg.jenkins.io/debian-stable binary/" \
  > /etc/apt/sources.list.d/jenkins.list
apt_get update -q

# --- Docker + Compose ------------------------------------------------------
log "Docker et Compose"
apt_get install -yq --allow-downgrades --allow-change-held-packages \
  "docker-ce=$DOCKER_VERSION" "docker-ce-cli=$DOCKER_VERSION" \
  "containerd.io=$CONTAINERD_VERSION" "docker-compose-plugin=$COMPOSE_VERSION" \
  docker-buildx-plugin
systemctl enable --now docker

# --- Jenkins ---------------------------------------------------------------
log "Jenkins"
apt_get install -yq --allow-downgrades --allow-change-held-packages "jenkins=$JENKINS_VERSION"
apt-mark hold jenkins docker-ce docker-ce-cli containerd.io docker-compose-plugin
systemctl enable jenkins

# --- Groupe docker : vagrant et jenkins utilisent Docker sans sudo ---------
log "Groupe docker"
usermod -aG docker vagrant
if ! id -nG jenkins | grep -qw docker; then
  usermod -aG docker jenkins
  systemctl restart jenkins          # prend en compte le nouveau groupe
fi
systemctl start jenkins

# --- Maven -----------------------------------------------------------------
log "Maven $MAVEN_VERSION"
if [[ ! -x /opt/apache-maven-$MAVEN_VERSION/bin/mvn ]]; then
  url="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MAVEN_VERSION/apache-maven-$MAVEN_VERSION-bin.tar.gz"
  fetch "$url" "$TMP/maven.tar.gz"
  fetch "$url.sha512" "$TMP/maven.sha512"
  echo "$(awk '{print $1}' "$TMP/maven.sha512")  $TMP/maven.tar.gz" | sha512sum -c -
  tar -xzf "$TMP/maven.tar.gz" -C /opt
fi
ln -sfn "/opt/apache-maven-$MAVEN_VERSION" /opt/maven
ln -sfn /opt/maven/bin/mvn /usr/local/bin/mvn

# --- kubectl et Minikube ---------------------------------------------------
# install_binary <nom> <url> : telecharge, verifie le SHA-256, installe
install_binary() {
  fetch "$2" "$TMP/$1"
  fetch "$2.sha256" "$TMP/$1.sha256"
  echo "$(awk '{print $1}' "$TMP/$1.sha256")  $TMP/$1" | sha256sum -c -
  install -m 0755 "$TMP/$1" "/usr/local/bin/$1"
}
log "kubectl $KUBECTL_VERSION"
if [[ $(kubectl version --client -o json 2>/dev/null | jq -r .clientVersion.gitVersion) != "$KUBECTL_VERSION" ]]; then
  install_binary kubectl "https://dl.k8s.io/release/$KUBECTL_VERSION/bin/linux/amd64/kubectl"
fi
log "Minikube $MINIKUBE_VERSION"
if [[ $(minikube version --short 2>/dev/null) != "$MINIKUBE_VERSION" ]]; then
  install_binary minikube "https://github.com/kubernetes/minikube/releases/download/$MINIKUBE_VERSION/minikube-linux-amd64"
fi

# --- Verification ----------------------------------------------------------
log "Attente de Jenkins"
code=000
for _ in $(seq 1 60); do
  code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/login || true)
  [[ $code == 200 ]] && break
  sleep 3
done
[[ $code == 200 ]] || { echo "Jenkins ne repond pas (HTTP $code)" >&2; journalctl -u jenkins -n 50 --no-pager; exit 1; }

log "Versions installees"
java -version 2>&1 | head -n1
mvn -version | head -n1
git --version
docker --version
docker compose version
echo "jenkins $(dpkg-query -W -f='${Version}' jenkins)"
echo "kubectl $(kubectl version --client -o json | jq -r .clientVersion.gitVersion)"
echo "minikube $(minikube version --short)"
sysctl vm.max_map_count fs.file-max
log "Termine : http://192.168.33.10:8080"
