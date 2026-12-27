#!/usr/bin/env bash
# Change le mot de passe d'un compte Jenkins quand on ne peut plus se connecter.
# Usage, dans la VM : sudo bash /workspace/infra/jenkins/reset_password.sh [utilisateur]
# Le mot de passe est saisi au clavier (invisible) et n'est jamais affiche ni garde en clair.
set -euo pipefail

JENKINS_USER="${1:-azizjouini05}"
JENKINS_HOME="${JENKINS_HOME:-/var/lib/jenkins}"
JENKINS_URL="${JENKINS_URL:-http://localhost:8080}"
RESTART_CMD="${RESTART_CMD:-systemctl restart jenkins}"

HOOK="$JENKINS_HOME/init.groovy.d/reset-password.groovy"
PASS_FILE="$JENKINS_HOME/.reset-password"
RESULT="$JENKINS_HOME/.reset-password.result"

[ "$(id -u)" -eq 0 ] || { echo "A lancer avec sudo."; exit 1; }

cleanup() { rm -f "$HOOK" "$PASS_FILE" "$RESULT"; }
trap cleanup EXIT

echo "New password for the Jenkins account '$JENKINS_USER' (nothing shows while you type)."
read -rsp "New password: " first; echo
read -rsp "Same password again: " second; echo
[ "$first" = "$second" ] || { echo "The two passwords are different. Nothing was changed."; exit 1; }
[ "${#first}" -ge 8 ] || { echo "Use at least 8 characters. Nothing was changed."; exit 1; }

install -d -o jenkins -g jenkins "$JENKINS_HOME/init.groovy.d"
install -m 600 -o jenkins -g jenkins /dev/null "$PASS_FILE"
printf '%s' "$first" > "$PASS_FILE"

# Jenkins execute ce script une seule fois au demarrage, puis on le supprime
cat > "$HOOK" <<GROOVY
import hudson.model.User
import hudson.security.HudsonPrivateSecurityRealm
def home = jenkins.model.Jenkins.get().rootDir
def passFile = new File(home, '.reset-password')
def result = new File(home, '.reset-password.result')
if (passFile.exists()) {
    def password = passFile.getText('UTF-8')
    passFile.delete()
    def user = User.getById('$JENKINS_USER', false)
    if (user == null) {
        result.text = 'unknown user'
    } else {
        user.addProperty(HudsonPrivateSecurityRealm.Details.fromPlainPassword(password))
        user.save()
        result.text = 'ok'
    }
}
GROOVY
chown jenkins:jenkins "$HOOK"

echo "Restarting Jenkins, about a minute..."
$RESTART_CMD

for _ in $(seq 60); do
    [ -s "$RESULT" ] && break
    sleep 3
done
[ "$(cat "$RESULT" 2>/dev/null)" = "ok" ] || { echo "Failed: $(cat "$RESULT" 2>/dev/null || echo 'no answer from Jenkins')"; exit 1; }

# Verifie la connexion ; le mot de passe passe par l'entree standard, pas par la ligne de commande
esc=${first//\\/\\\\}; esc=${esc//\"/\\\"}
for _ in $(seq 40); do
    code=$(printf 'user = "%s:%s"\n' "$JENKINS_USER" "$esc" | curl -s -K - -o /dev/null -w '%{http_code}' "$JENKINS_URL/me/api/json" || true)
    case "$code" in
        200) echo "Done: password changed, and signing in as '$JENKINS_USER' works."; exit 0 ;;
        401) echo "Password saved, but Jenkins refused it."; exit 1 ;;
    esac
    sleep 3
done
echo "Password saved, but Jenkins did not answer in time."
exit 1
