# PROGRESS

## Status (2026-12-26)
Phases 1 to 3 done and verified. Next: Phase 4 (Jenkins and SonarQube).
Phase 3 is on branch `phase-3-docker`, not merged into `main` yet.

### Phase 3 checks
- Both images build in the VM; the backend runs as uid 10001
- Created an entreprise through the website in a browser at http://192.168.33.10:8081
- It is still there after `docker compose down` then `up`
- Deep link /equipes, API 404 through nginx, backend on 8089 and Adminer page on 8082 all respond (Adminer login not tested)
- MySQL is not reachable from Windows
- Start takes 37 to 84 s

### Open issue: the VM freezes when the laptop is on battery
- Three whole-VM freezes (254 s, 251 s, 393 s), all after the laptop was unplugged at 19:19 local time.
  None in the 26 minutes before, while plugged in. Strong correlation, not proven yet.
- VBox.log shows "Guest seems to be unresponsive" and "TM: Giving up catch-up attempt" for each one.
- Action: keep the laptop plugged in, then check VBox.log for new freezes during Phase 4.
- If it still freezes while plugged in: try fewer CPUs, then discuss the Windows hypervisor with the user.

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
- Not tested: a VM restart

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
- VM: 12 GB RAM by default (VM_RAM overrides), 4 CPUs, 64 GB maximum disk.
- fs.file-max is set to 2097152 (SonarQube needs at least 131072).
- Low-RAM start/stop scripts are added as each group (ci, k8s, monitoring) appears.

## Host PC
- Windows 11 Home, i7-12650HX (20 threads), 31.7 GB RAM, 58.8 GB free on C: during the build (user's figure)
- VirtualBox 7.2.24 and Vagrant 2.4.9 installed and checked

## Pinned versions (in infra/install_devops_tools.sh)
Jenkins 2.580.3, Docker 29.10.2, Compose 5.8.1, Maven 3.9.16, kubectl 1.38.0, Minikube 1.39.0, JDK 21

## Next step
Phase 4: laptop plugged in, merge `phase-3-docker`, first Jenkins login (user), SonarQube container, Jenkinsfile,
GitHub repo and Docker Hub token (created by the user and typed into Jenkins, never in chat).
