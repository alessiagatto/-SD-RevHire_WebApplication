# Security and Quality Report – RevHire WebApplication

## 1. Tool Integration

Per completare la strategia di sicurezza e qualità della pipeline CI/CD (`.github/workflows/ci.yml`), sono stati integrati **GitGuardian**, **Snyk** e **SonarQube Cloud** configurando i rispettivi token come **GitHub Secrets** (`GITGUARDIAN_API_KEY`, `SNYK_TOKEN`, `SONAR_TOKEN`):

* **GitGuardian:** collegato al repository tramite la GitHub App ufficiale per il monitoraggio continuo e integrato nella pipeline tramite `ggshield` per il *secret scanning* automatico.
* **Snyk:** collegato al progetto Maven per il *vulnerability scanning* delle dipendenze e integrato in `.github/workflows/ci.yml` tramite **Snyk CLI** (con fix del `JAVA_HOME` nella PR #7).
* **SonarQube Cloud:** integrato nella pipeline per l'analisi statica del codice (SAST), la rilevazione di vulnerabilità, *security hotspots*, duplicazioni e *code coverage* sul branch `main`.

---

## 2. Security Findings

### GitGuardian (Secret Scanning)
La scansione iniziale ha individuato **6 incidenti storici** ereditati dal repository originale. Ogni segnalazione è stata analizzata manualmente, documentata e classificata:
* **False positive** (es. la variabile JavaScript `newP`).
* **Test credential** (credenziali fittizie presenti nei test).
* **Low risk** (credenziali locali Oracle/Spring in `application.properties`).

Stato finale nella dashboard di GitGuardian: **0 incidenti aperti (`0 open`)**.

### Snyk (Vulnerability Management)
La scansione iniziale del `pom.xml` rilevava **162 vulnerabilità** (`24 Critical`, `62 High`, `62 Medium`, `14 Low`). Attraverso interventi incrementali verificati dalla CI/CD (**all checks green**), il totale è sceso a **2 sole vulnerabilità residue**:
1. **Fix PR automatica (162 → 161):** aggiornata `org.springframework.security:spring-security-crypto` alla `6.3.9` per mitigare un *Timing Attack* (**CWE-208**, CVSS 6.9).
2. **Patch Spring Boot (161 → 153):** aggiornato `spring-boot-starter-parent` da `3.2.5` a `3.2.12`.
3. **Migrazione a Spring Boot 4.0.11 (PR #5, branch `fix-snyk-boot-4`):** rimosse in blocco le dipendenze transitive vulnerabili della serie 3.x.
4. **Aggiornamento JAXB a 4.0.10 (PR #6, branch `fix-snyk-remaining`):** risolta la vulnerabilità **XXE** residua.
5. **Fix Snyk CLI in CI (PR #7, branch `fix-ci-snyk`):** corretto `JAVA_HOME` nel workflow per l'esecuzione stabile di Snyk CLI.

* **Debito tecnico residuo:** rimangono aperte **2 vulnerabilità transitive di severità Medium** su `ch.qos.logback:logback-classic@1.5.38` (da `spring-boot-starter-webmvc@4.0.11`), entrambe **Directory Traversal (CWE-22)** con CVSS `6.3` e `5.9`. La correzione richiede l'upgrade a `spring-boot-starter-webmvc@4.2.0`, pianificato come intervento futuro.

### SonarQube Cloud (Log Injection)
Tutte le segnalazioni di **Log Injection** nei controller (`ApplicationController`, `AuthController`, `JobController`, `JobSeekerUIController`) e nei service (`ApplicationServiceImpl`, `AuthServiceImpl`, `JobServiceImpl`, `ResumeServiceImpl`) sono state corrette sanitizzando gli input con `.replaceAll("[\\r\\n\\t]", "_")`.

---

## 3. Code Quality Metrics

In seguito alla sanitizzazione delle *Log Injection* e al merge delle PR di sicurezza, **SonarQube Cloud** e la pipeline GitHub Actions registrano:

| Metrica | Stato finale |
| :--- | :---: |
| **Security Issues** | **0** |
| **Security Hotspots** | **0** |
| **New Issues (su PR di sicurezza)** | **0** |
| **Duplication on New Code** | **0.0%** |
| **Build & CI/CD Checks (`mvn verify`)** | **SUCCESS** |

Il repository mantiene inoltre il rispetto delle soglie di *code coverage* e l'assenza di regressioni sui test esistenti.

---

## 4. Lessons Learned

Integrare **secret scanning**, **vulnerability management** e **code quality analysis** direttamente nella pipeline CI/CD ha dimostrato tre aspetti chiave per la *software dependability*:
* **Prevenzione automatica (*Automated Security Gates*):** individuare segreti esposti, dipendenze vulnerabili e problemi di configurazione della pipeline (come il `JAVA_HOME` per Snyk CLI) prima che il codice raggiunga `main` riduce drasticamente il rischio di errori in produzione.
* **Gestione iterativa delle dipendenze transitive:** le singole *fix PR* automatiche risolvono efficacemente le dipendenze dirette, ma per abbattere le vulnerabilità transitive è spesso necessario pianificare aggiornamenti strutturali del framework (come il passaggio a Spring Boot `4.0.11` e JAXB `4.0.10`).
* **Trasparenza sul debito tecnico:** quando una fix residua richiede un salto di versione potenzialmente impattante (come `spring-boot-starter-webmvc@4.2.0` per le 2 issue Medium su `logback-classic`), la scelta migliore è tracciarla esplicitamente e documentare la decisione invece di forzare modifiche non testate.