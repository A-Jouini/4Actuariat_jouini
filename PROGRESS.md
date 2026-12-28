# PROGRESS

## Status (2026-12-27)
Phases 1 to 6 done, on `main` and pushed to https://github.com/A-Jouini/4Actuariat_jouini (public).
Left: Phase 7 (notifications) and Phase 8 (final deliverables).

### Phase 5 checks
- Kubernetes 1.37.0 (newest that Minikube 1.39 supports; 1.38 only gave a warning), 3 GB, static IP 192.168.49.2
- Deployed build 3 with Jenkins's own limited account; it cannot delete nodes or pods, or read kube-system secrets
- From Windows: site on 30080, deep link and API on 30081 all return 200
- Data created through the site is still there after deleting the MySQL pod (back in 8 s)
- Deleting a backend pod: replaced within 5 s, and 100 requests out of 100 succeeded meanwhile
- Automatic deployment: pipeline 4 (12 min 48 s, 10 stages green) replaced version 3 with version 4 by itself, data intact
- The first MySQL start took over 3 minutes, so its startup probe allows 10

### Phase 6 checks
- All 4 targets UP: VM, Jenkins and each of the 2 Spring pods
- Every dashboard query returns data; Grafana loads the dashboard and data source from the repo
- CPU alert triggered on purpose: inactive -> pending (15:32:28) -> firing (15:34:30), received by Alertmanager
- 5xx alert triggered with 50 real errors (update sent without an id): received by Alertmanager within 30 s
- The Jenkins executor alert is loaded and valid, but has not been triggered
- Prometheus found the new pods by itself after the rollout; the whole Grafana dashboard was checked in the browser
- Alertmanager shows alerts on port 9093 only; sending emails belongs to Phase 7
- Memory with everything running: about 4.6 GB still available out of 9.7 (no pipeline running)
- Grafana password: random, in the untracked infra/monitoring/.env

### Phase 4 checks
- A push to GitHub starts the pipeline by itself (Jenkins polls every 2 minutes)
- Build 1 of `main`: all 9 stages green in about 13 minutes; build 2 (vulnerability fixes): green in about 9 minutes
- Both images are on Docker Hub, tagged with the build number and `latest` (checked through the Docker Hub API)
- SonarQube before -> after: vulnerabilities 12 -> 0, coverage 64.3% -> 77.8%; bugs, code smells, duplication and debt 0 both times
- The first analysis checks no gate condition (no new code yet); build 2 checked them: 100% coverage on new code
- Quality Gate proved on the throwaway branch `essai-quality-gate`: build 3 failed with 3 new issues, and Package, Images
  Docker and Docker Hub were skipped. Build 2 had passed with bad code, because that commit was dated before the
  branch's first analysis, so SonarQube treated it as old code
- The "add must not overwrite" fix was also tried on real MySQL through nginx; test rows removed afterwards
- SonarQube analyses the backend only; the frontend is tested and built but not analysed

### Phase 4 notes
- Jenkins credentials must be in the System store (`sonar-token`, `dockerhub`). They were first saved in the personal store,
  which pipelines cannot read; a duplicate copy is still there and can be deleted.
- SonarQube: `sonar.validateWebhooks.allowedAddresses` must contain 192.168.33.10 or the webhook is refused
- Lost Jenkins password: infra/jenkins/reset_password.sh (tested on a throwaway Jenkins, then used for real)
- Tokens expire after 30 days (created 2026-12-27). Revoke them at the end of the project.

### Phase 3 checks
- Both images build in the VM; the backend runs as uid 10001
- Created an entreprise through the website in a browser at http://192.168.33.10:8081
- It is still there after `docker compose down` then `up`
- Deep link /equipes, API 404 through nginx, backend on 8089 and Adminer page on 8082 all respond (Adminer login not tested)
- MySQL is not reachable from Windows
- Start takes 37 to 84 s

### Solved: the VM froze for 4 to 6 minutes at a time (5 times on 2026-12-26)
- First theory, laptop on battery, was wrong: two freezes happened while plugged in.
- Cause: VirtualBox bug https://github.com/VirtualBox/virtualbox/issues/1003, open and present in 7.2.24. With the
  Windows hypervisor active, the VM's last CPU runs all timers; a busy program there stops the whole VM.
- Reproduced: a 3 s busy loop on the last CPU froze the VM 3 times out of 3, on the first CPU 0 out of 3.
- Fix: the VM gets VM_CPUS + 1 CPUs and Linux uses only VM_CPUS (`nr_cpus`), so the last one stays free.
- After the fix: 8 single-CPU runs and 3 runs of 8 parallel jobs, no freeze. Keep checking VBox.log for "Giving up catch-up".
- The VM restart was tested at the same time: Jenkins and Docker come back on their own.

### Phase 2 checks (run in the VM)
- `mvn clean verify` without MySQL: 26 tests pass, JaCoCo 66% of instructions, 64% of lines
- Frontend in node:24.24.0-alpine: `npm ci`, 4 tests and the production build all pass
- Packaged jar against mysql:8.0: create and list work, unknown IDs return 404, `/actuator/env` returns 404, Prometheus metrics present
- The regression test fails when the old `updateEquipe` code is restored (projects drop from 1 to 0)
- Backend startup takes about 27 s in the VM: allow for this in health checks and Kubernetes probes
- Known limit, not fixed: an update sent without an id is not handled as a 404

### Phase 1 checks
- `vagrant up` from nothing: exit 0 (run with VM_RAM=6144; the 12 GB default has not been run)
- `vagrant provision` a second time: exit 0 in 33 s; packages, binaries, service start times and the Jenkins setup password unchanged
- All tools print their version; kernel settings are applied
- `vagrant` and `jenkins` both use Docker without sudo; hello-world ran
- Jenkins 2.580.3 returns HTTP 200 on http://192.168.33.10:8080 from Windows
- Java trusts all 112 system certificates and Maven downloads over HTTPS (warnings in the first install log are harmless)
- Performance: VirtualBox falls back to the Windows hypervisor (VT-x unavailable). Hashing 1 GB took 11.3 s in the VM and 2.8 s on the host. This is a rough comparison: the programs differ and other checks were running. Disk writes: 84 MB/s.

## Project values
- Class: 4Actuariat -> repo `4Actuariat_jouini`
- Images: `azizjouini05/jouiniaziz_4actuariat_backend` and `..._frontend` (Docker requires lowercase)
- GitHub user: A-Jouini
- Git author: Aziz Jouini, school email, set in this repo's local config only
- Docker Hub user: azizjouini05
- Deadline: exact date unknown, possibly 1 to 2 days after 2026-12-26. Priority: finish the required phases first.
- Validation takes place on this PC (confirmed acceptable by the user).

## Decisions
- The project runs on this PC, and Aziz will work on it here. VM sizing targets this PC.
  Low-RAM scripts are still planned, because this PC often has only about 9 GB of RAM free.
- Windows hypervisor and Memory Integrity stay on; measure VirtualBox performance first.
- VM: 10 GB RAM by default (VM_RAM overrides; this PC has about 10 GB free beside a 6 GB VM), 4 CPUs plus 1 reserved, 64 GB maximum disk.
- fs.file-max is set to 2097152 (SonarQube needs at least 131072).
- Low-RAM start/stop scripts are added as each group (ci, k8s, monitoring) appears.

## Host PC
- Windows 11 Home, i7-12650HX (20 threads), 31.7 GB RAM, 58.8 GB free on C: during the build (user's figure)
- VirtualBox 7.2.24 and Vagrant 2.4.9 installed and checked

## Pinned versions (in infra/install_devops_tools.sh)
Jenkins 2.580.3, Docker 29.10.2, Compose 5.8.1, Maven 3.9.16, kubectl 1.38.0, Minikube 1.39.0, JDK 21

### Phase 7 and 8 checks
- Update without an id: 400 instead of 500, checked by 4 new tests (33 in total) and on the live site
- Requests during a deployment: pipeline 4 lost 8 of 540 (MySQL also restarted that time). After adding a 10 s `preStop` wait,
  pipeline 5 lost 0 of 364 (MySQL did not restart). Two things differed, so the exact cause of the 8 failures is not proven
- PetClinic job and email server settings validated on a temporary Jenkins, then applied to the real one. PetClinic has not been run yet
- Every command of `docs/TP_KUBERNETES.md` tested, then the `tp` namespace removed. Aziz still has to do it and write the answers

- Rebuild test (second VM, public repo, 2026-12-27): `vagrant up` took 8 min, every service and page worked, test record saved.
  Not a clean pass the first time: Kubernetes took 33 min because the PC slept for 24 min, and the backend exceeded
  the 10 min default limit (it became ready about 4 min later). Limits raised: `progressDeadlineSeconds` 1200, pipeline wait 900 s.
  Repeated with the images deleted: whole app ready in 1 min 53 s (so the new limits were not needed that time)

- Restart of the main VM: Minikube refused to start once because Docker was still busy just after boot.
  `setup_k8s.sh` now waits for Docker. Afterwards all services, 4 targets, the data and the Jenkins credentials were back

## Next step
`smtp` credential from the user, then the email step in the Jenkinsfile, missing screenshots (`docs/CAPTURES.md`),
PetClinic run and Kubernetes workshop by Aziz, final secret scan, token revocation.
The clone `C:/devops-essai` (rebuild test) is left for the user to delete.
