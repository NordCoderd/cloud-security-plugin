<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Cloud (IaC) Security Changelog

## [2.1.0] 21-12-2026

### Added

- Added per-rule checkboxes in inspection settings for multi-rule Dockerfile (`USER`, `FROM`, `CMD`/`ENTRYPOINT`, `COPY`/`ADD`, `EXPOSE`, `RUN`) and Docker Compose inspections, allowing individual checks to be disabled independently ([#10](https://github.com/NordCoderd/cloud-security-plugin/issues/10)).

### Fixed

- Fixed a false positive in the Dockerfile `USER` inspection (`User should be declared`) when the final stage inherits a non-root user from a previous build stage ([#9](https://github.com/NordCoderd/cloud-security-plugin/issues/9)).
- Fixed missed detections in the Dockerfile `USER` inspection for `root:<group>` / `0:<group>`, braced variables (`USER ${var}`), and commands with multiple spaces or tabs (also improving whitespace parsing for `EXPOSE` and `RUN cd`), and fixed the `Add nobody user` quick fix to insert a proper whitespace PSI element.
- Fixed a false positive in the Dockerfile `WORKDIR` inspection (`WORKDIR path not absolute`) for valid absolute paths containing periods, trailing slashes, spaces, special POSIX characters, embedded variables, or Windows forward slashes, and tightened validation of invalid drive letters, malformed variables, and mismatched quotes ([#8](https://github.com/NordCoderd/cloud-security-plugin/issues/8)).

Thanks to [@MonstraG](https://github.com/MonstraG) for reporting these issues and suggesting the improvement.

## [2.0.21] 02-05-2026

### Updated

- Updated description because the plugin icon is stretched to whole page.

## [2.0.20] 02-05-2026

### Fixed

- Fixed false positives for dnf, yum, zypper, pip, and apk cache-cleanup inspections when the same Docker `RUN` command uses a measured BuildKit cache mount target.

## [2.0.19] 01-05-2026

### Fixed

- Fixed false positive for apk no cache arg detection, thanks to [m0nclous](https://github.com/m0nclous)

## [2.0.18] 10-04-2026 

### Changed
- Updated plugin to support new version of the IntelliJ Platform, thanks to [kylichist](https://github.com/kylichist)

## [2.0.17] 15-03-2026

### Added

- Inspection: [wget without recommended flags](https://protsenko.dev/infrastructure-security/avoid-wget-without-progress-or-quiet/)

## [2.0.16] 07-02-2026

### Fixed
- Fixed an [issue](https://github.com/NordCoderd/cloud-security-plugin/issues/4) with false positive during curl to bash analysis.

Thanks to [@avbasov](https://github.com/avbasov) for reporting it.

## [2.0.15] 16-12-2025

### Fixed
- Fixed issues for CLI mode through Qodana

## [2.0.14] 13-10-2025

### Changed

- Docker Compose inspections were rewritten to better YAML analyze approach

Please support plugin by starring [GitHub repository](https://github.com/NordCoderd/cloud-security-plugin)

## [2.0.13] 21-09-2025

Small cosmetic changes

Read my latest blog: [IntelliJ IDEA Plugin Development: What Have I Learned](https://protsenko.dev/intellij-idea-plugin-development-what-have-i-learned/)

## [2.0.12] 14-09-2025

### Added
- Docker Inspection: [Using pip installation without --no-cache-dir](https://protsenko.dev/infrastructure-security/using-pip-install-without-no-cache-dir/)

## [2.0.11] 30-08-2025

### Added
- Docker Inspection: [Use apk add with --no-cache](https://protsenko.dev/infrastructure-security/simplify-your-apk-cache-clean-strategy/)

Read more about every implemented [Docker Best Practices](https://protsenko.dev/docker-best-practices-to-secure-and-optimize-your-containers/) in the plugin.

## [2.0.10] 23-08-2025

### Changed
- Updated description of the plugin.

## [2.0.9] 16-08-2025

Read more about [Kubernetes Security Best Practices](https://protsenko.dev/kubernetes-security-top-12-best-practices-to-protect-your-cluster/)

### Changed
- Enforcing using YAML plugin as required.

## [2.0.8] 09-08-2025

### Added
- Kubernetes Security Standards: [Disallowed volume type](https://protsenko.dev/infrastructure-security/disallowed-volume-type/)
 
## [2.0.7] 03-08-2025

### Changed
- Forcing ktlint rules in the project
- Performed the following refactor

## [2.0.6] 21-07-2025

### Changed
- Naming of fields for internalization
- Performed small refactoring
- Added referral for documentation site

## [2.0.5] 13-07-2025

### Added
- Kubernetes Security Standards: [Insecure sysctls](https://protsenko.dev/infrastructure-security/insecure-sysctls/)

## [2.0.4] 05-07-2025

### Added
- Kubernetes Security Standards: [Setting custom SELinux options](https://protsenko.dev/infrastructure-security/setting-selinux-is-restricted/)
- Kubernetes Security Standards: [Non-Default /proc mount](https://protsenko.dev/infrastructure-security/insecure-proc-mount/)
- Kubernetes Security Standards: [Unconfined seccomp profile](https://protsenko.dev/infrastructure-security/insecure-seccomp-profile/)

## [2.0.3] 22-06-2025

### Changed
- Performed refactoring of kubernetes inspections

### Added
- Kubernetes Security Standards: AppArmor is disable or override
- Kubernetes Security Standards: HostPort is used

## [2.0.2] 21-06-2025

### Added
- Kubernetes Security: detect using privileged containers
- Kubernetes Security: detect sharing the host namespace
- Kubernetes Security: detect using insecure hostPath volume types

### Changed
- Non-root containers inspection is more relaxed and analyzes only prohibited values.

### Blog
- Check out this [blog post](https://protsenko.dev/2025/06/14/cloud-security-plugin-for-jetbrains-ide-dev-diary-2/) about new features, rebranding, and plans for the plugin.

## [2.0.1] 15-06-2025

### Added
- Kubernetes Security: detect insecure capabilities for containers
- Quick fixes for non-root containers inspection

### Changed
- Places for highlighting non-root containers

## [2.0.0] 11-07-2025

This version marks a major step in the plugin’s lifecycle.  
In this release, I have begun implementing Kubernetes rules and completed the rebranding.

### Added
- Kubernetes: Detect non-root containers to align with the NSA Kubernetes Hardening Guide

### Updated
- Plugin name made more concise
- New branded logo featuring the dog “Jessica”

## [1.1.8] 08-06-2025

### Fixed
- Issue with analyzing docker compose files

### Improved
- Correct YAML key matching based on qualified names

## [1.1.7] 02-06-2025

### Fixed
- Fixed a problem with false negatives on [Dockerfile: Consolidate Multiple RUN Instructions](https://protsenko.dev/infrastructure-security/multiple-consecutive-run-commands/)

### Written
- [Read](https://protsenko.dev/2025/03/24/how-i-made-docker-linter-for-intellij-idea-and-other-jetbrains-ide/) my article about my experience creating this IDE plugin.

## [1.1.6] 14-05-2025

### Changed
- fixed issue with fetching digest
- updating IDEA until version

## [1.1.5] 04-03-2025

### Changed
- name: name of the plugin points to IaC security

## [1.1.4] 25-02-2025

### Added
- new rule: 'useradd' without the '-l' flag and a high UID may lead to an excessively large image.

## [1.1.3] 18-02-2025

### Added
- new rule: consecutive run commands

### Fixed
- issue: problem with replacing image version tag to digest

## [1.1.2] 13-02-2025

### Added
- New documentation for each highlighted problem
- Each problem have a link to the documentation

### Changed
- Adjusted highlighting for some problems

## [1.1.1] 09-02-2025

### Changed
- Start working on the documentation
- YAML plugin is optional for the plugin.

## [1.0.10] 06-02-2025 [skipped on marketplace as 1.1.1 approved firstly]

### Fixed
- Fixed issue(s) with applying quick fix to the PSI elements. Thanks to [boss-chifra](https://github.com/boss-chifra) for report
- Fixed issues with some inspections in newer versions of IDE's
- Fixed issue with false-positive triggering when image described as alias of another image

### Changed
- All inspections are used bundled DockerfileVisitor instead new one.  

## [1.0.9] 04-02-2025

### Changed
- fixed bug with checking --no-recommends for apt-get
- fixed bug with checking package-manager update instruction without install

## [1.0.8] 26-01-2025

### Added
- docker-compose support: using privileged in a service

### Changed
- docker-compose support: works with any yaml files that starts with docker

## [1.0.7] 15-01-2025

### Changed
- Removing env with secret remove entire line instead only variable
- Quick action to replace digest shows before quick action with adding user
- Inspections works with different file names of Dockerfiles 
- Healthcheck CMD instruction no more conflicting with existed CMD

### Added
- Quick action for removing referring to the current image
- Tracking image versions from environment variables

## [1.0.6] 11-01-2025

### Added
- docker-compose support: exposing insecure ports

## [1.0.5] 04-01-2025

### Added
- docker-compose support: using root user
- missing HEALTHCHECK instruction
- using apt instead apt-get or apt-cache

### Fixed
- bug with removing stage name after using quick fix


## [1.0.4] 28-10-2024

### Added
- docker-compose support: using unsafe images

## [1.0.3] 06-10-2024

### Added
- Added zypper, dnf, yum auto-confirm checks
- Added additional zypper dist-upgrade check
- Use arguments JSON notation for CMD and ENTRYPOINT arguments

### Changed

- Improved tracking image name specified by arguments
- Inspections merged by Dockerfile instructions
- Improved thread-safety for complex inspections

## [1.0.2] - 01-10-2024

### Added

- Looking for secrets in environment variables
- Looking for curl bashing
- Looking for unsafe RUN calls with dynamic arguments 
- Looking for apt-get without --no-install-recommends
- RUN inspections works with JSON notation

### Changed

- Most of RUN inspections were merge to one and moved to extensions
- USER command now tracking ARGS variables
- Updated highlighting types
- Higher supported IDE version now is 243
- Improved FROM parser for supporting image names with slash

## [1.0.1] - 15-09-2024

### Changed

- Added 23 docker inspections with actionable quick fixes
