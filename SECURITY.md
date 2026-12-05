# Security Policy

## Supported Versions

Only the latest version on the `main` branch of **RevHire WebApplication** is actively maintained with security updates.

| Version | Supported |
| ------- | --------- |
| `main` (1.0.0) | :white_check_mark: |
| Older commits | :x: |

## Reporting a Vulnerability

Please **do not** report security vulnerabilities through public GitHub Issues.

If you discover a security vulnerability, please report it privately using **GitHub Private Vulnerability Reporting** (under the **Security > Advisories** tab) or by contacting the repository maintainers directly. Include:
- A clear description of the vulnerability and affected component;
- Steps to reproduce or a proof-of-concept;
- Potential impact on confidentiality, integrity, or availability.

We will acknowledge receipt within **48 hours** and provide an assessment and remediation timeline.

## Vulnerability Remediation & Dependency Policy

- **Prioritization:** `Critical` and `High` severity alerts detected by **CodeQL** or **Dependabot** act as blocking quality gates in the CI/CD pipeline and are remediated within **24–48 hours**. `Medium` and `Low` issues are triaged and scheduled for subsequent iterations.
- **Dependabot Pull Requests:** Dependency updates for Maven (`pom.xml`) are generated weekly and merged only after passing all automated JUnit tests, JaCoCo quality gates, and CodeQL checks in CI/CD.
- **Secrets Management & Rotation:** Secrets are never committed to the repository (enforced via **Secret Scanning** and **Push Protection**). If any credential (`DOCKER_USERNAME`, `DOCKER_PASSWORD`, `CODECOV_TOKEN`, or database credentials) is suspected to be compromised, it is immediately revoked, regenerated, and updated in **GitHub Actions Secrets**.