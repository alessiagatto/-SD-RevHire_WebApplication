# Report sulla Sicurezza e Analisi Statica – RevHire WebApplication

Questo documento descrive la configurazione degli strumenti di sicurezza GitHub, i risultati delle scansioni automatizzate e gli interventi effettuati per **RevHire WebApplication**.

---

## 1. Panoramica e configurazione degli strumenti

Per garantire il monitoraggio continuo delle vulnerabilità nel ciclo di sviluppo di **RevHire WebApplication** (Java 21, Spring Boot 3.2.5, Maven), sono stati abilitati e integrati tre meccanismi di sicurezza:

1. **Dependabot Alerts & Security Updates (`.github/dependabot.yml`):** configurato per l'ecosistema `maven` sulla directory root (`/`) con frequenza settimanale (`weekly`, ogni lunedì alle `09:00` Europe/Rome) verso il branch `main`, fino a 5 pull request concorrenti etichettate con `dependencies` e `security`.
2. **Code Scanning con CodeQL (`.github/workflows/codeql-analysis.yml`):** workflow GitHub Actions eseguito a ogni `push` e `pull_request` su `main`. Compila il progetto con profilo di test (`mvn clean compile -Dspring.profiles.active=test`) ed esegue `github/codeql-action/analyze@v3` per il linguaggio Java utilizzando la suite di query `security-and-quality`.
3. **Secret Scanning:** abilitato nelle impostazioni del repository per individuare automaticamente eventuali credenziali, chiavi API o token esposti nei commit e nella cronologia Git.

---

## 2. Riepilogo dei risultati

| Strumento di sicurezza | Alert totali | Distribuzione per severità / stato |
| :--- | :---: | :--- |
| **Dependabot Vulnerabilities** | 1 | **0 Open**, **1 Closed** (1 High risolta tramite PR #1) |
| **CodeQL Code Scanning** | 48 | **1 High**, **39 Medium**, **8 Note** |
| **Secret Scanning** | 0 | **0 Open** (nessun segreto esposto rilevato) |

---

## 3. Analisi dei risultati e interventi effettuati

### 3.1 Gestione delle dipendenze (Dependabot)
* **Segnalazione:** Dependabot ha rilevato **1 vulnerabilità di severità High** (*Spring Security Does Not Enforce Password Length*) relativa alla dipendenza `org.springframework.security:spring-security-crypto` dichiarata nel `pom.xml`.
* **Intervento effettuato:** Dependabot ha generato automaticamente la **Pull Request #1** (`Bump org.springframework.security:spring-security-crypto from 6.2.5 to 6.3.8`). Dopo aver verificato il superamento della suite JUnit nella pipeline CI/CD e l'assenza di conflitti, la PR #1 è stata integrata in `main`, azzerando gli alert aperti (**0 Open**).

### 3.2 Analisi statica del codice (CodeQL)
La scansione CodeQL sul codice sorgente Java ha evidenziato **48 alert**:
* **Severità High (1 alert):** *Uncontrolled data used in path expression* (`ResumeServiceImpl.java:184`), dovuto alla costruzione di percorsi sul filesystem a partire da nomi file forniti dall'utente senza normalizzazione canonica (*Path Traversal*).
* **Severità Medium (39 alert):**
  * *Information exposure through an error message* (1 alert in `ResumeController.java:59`), causato dall'esposizione diretta dei dettagli delle eccezioni nelle risposte HTTP.
  * *Log Injection* (38 alert distribuiti tra `AuthController`, `JobController`, `ApplicationController`, `JobSeekerController`, `AuthServiceImpl`, `JobServiceImpl`, `ApplicationServiceImpl`, `EmployerServiceImpl` e `ResumeServiceImpl`), dovuti alla registrazione nei log SLF4J di parametri non sanitizzati provenienti dall'utente.
* **Note / Qualità del codice (8 alert):** 4 *Missing `@Override` annotation*, 2 *Unread local variable*, 1 *Useless parameter* (`JobController.java:37`) e 1 *Use of default `toString()`* (`User.java:14`).

### 3.3 Secret Scanning
* **Segnalazione:** **0 alert** rilevati. I file locali contenenti credenziali sensibili (come `.env`) restano esclusi dal tracciamento Git tramite `.gitignore`.

---

## 4. Piano di mitigazione e mantenimento

Per consolidare la postura di sicurezza nelle prossime iterazioni vengono pianificati due interventi mirati sul codice applicativo e mantenuto attivo il workflow `.github/workflows/codeql-analysis.yml` su `main`:
1. **Protezione da Path Traversal:** normalizzare i percorsi dei curriculum tramite `Path.normalize()` verificando che il file risolto resti all'interno della directory di upload autorizzata.
2. **Sanitizzazione dei log e gestione sicura degli errori:** rimuovere i caratteri di controllo (`CR`/`LF`) dagli input utente prima del logging e sostituire i messaggi d'eccezione grezzi in `ResumeController` con risposte HTTP generiche.