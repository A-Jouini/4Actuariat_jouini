# PROGRESS

## Status (2026-12-26)
Phase 1 done and verified. Waiting for the go-ahead for Phase 2.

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
- Images: `<dockerhub_user>/jouiniaziz_4actuariat_backend` and `..._frontend` (Docker requires lowercase)
- GitHub user: A-Jouini
- Git author: Aziz Jouini, school email, set in this repo's local config only
- Docker Hub user: none yet, Aziz must create an account before Phase 4
- Deadline: not given yet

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
Phase 2: import the teacher's app, remove the duplicate backend, fix the known traps, add tests, JaCoCo and Actuator.
