# Report sulla Sicurezza e Analisi Statica – RevHire WebApplication

Questo documento illustra le scelte progettuali adottate per integrare la sicurezza nel ciclo di sviluppo di **RevHire WebApplication** secondo il principio *Shift Left*, insieme agli esiti delle verifiche automatizzate.

---

## 1. Architettura di Sicurezza e Configurazione

Per proteggere il ciclo di sviluppo prima che codice o container raggiungano il ramo principale, la sicurezza è stata strutturata su **quattro livelli integrati**:

### 1. Integrazione bloccante nella CI/CD Pipeline (`.github/workflows/ci.yml`)
Anziché mantenere due workflow paralleli e indipendenti (che avrebbero consentito alla CI di completarsi positivamente e al workflow `docker-build.yml` di pubblicare su DockerHub un'immagine vulnerabile in caso di fallimento di CodeQL), i controlli di sicurezza sono stati integrati come **primo stadio obbligatorio** tramite il job `security` (`CodeQL & Dependabot Checks`) all'interno del workflow `.github/workflows/ci.yml`, vincolando il job `test` con `needs: security`. Questo job compila il progetto (`mvn clean compile -Dspring.profiles.active=test`), esegue l'analisi statica CodeQL per `java` con la suite `security-and-quality` e verifica tramite API GitHub (`gh api repos/.../dependabot/alerts`) l'assenza di alert Dependabot aperti, interrompendo immediatamente test, packaging del JAR e rilascio Docker in caso di vulnerabilità `Error`/`High` o dipendenze compromesse.

### 2. Code Scanning periodico con CodeQL (`.github/workflows/codeql-analysis.yml`)
Il workflow dedicato per il linguaggio `java` con suite `security-and-quality` (senza configurazioni custom aggiuntive) è stato configurato esclusivamente su trigger settimanale (`schedule: cron: '0 6 * * 1'`) e manuale (`workflow_dispatch`). Rimuovendo i trigger su `push` e `pull_request` (già coperti dal job `security` nella CI) si evitano esecuzioni duplicate ad ogni commit, garantendo al contempo una scansione periodica con le regole CodeQL aggiornate da GitHub anche nei periodi privi di nuovi push.

### 3. Gestione delle dipendenze con Dependabot (`.github/dependabot.yml`)
Il monitoraggio dell'ecosistema `maven` (`/`) è configurato con pianificazione settimanale (`interval: "weekly"`), con limite massimo di `10` Pull Request concorrenti (`open-pull-requests-limit: 10`), prefisso `deps:`, assignee l'owner del repo e reviewer i membri del team. La cadenza `weekly` anziché `daily` evita una frammentazione eccessiva di PR automatiche sulle librerie del `pom.xml`.

### 4. Secret Scanning & Push Protection
Abilitati nativamente in *Settings > Code security and analysis* senza custom pattern aggiuntivi (poiché lo stack utilizza formati standard), questi controlli sono affiancati dall'esclusione del file locale `.env` tramite `.gitignore` e dalla cifratura delle credenziali CI/CD (`DOCKER_USERNAME`, `DOCKER_PASSWORD`, `CODECOV_TOKEN`) nei *GitHub Actions Secrets*. In questo modo la *Push Protection* blocca a monte qualsiasi `git push` contenente token o password, impedendone l'esposizione nella cronologia Git.

---

## 2. Riepilogo dei Risultati e Metriche

I report aggiornati sono consultabili direttamente nell'interfaccia GitHub del repository alle sezioni:
- **CodeQL Code Scanning:** tab **`Security` > `Code scanning`** (e nei log del job `CodeQL & Dependabot Checks` nella tab **`Actions`**).
- **Dependabot Alerts:** tab **`Security` > `Dependabot`** (e in **`Insights` > `Dependency graph` > `Dependabot`**).
- **Secret Scanning:** tab **`Security` > `Secret scanning`**.

| Strumento di sicurezza | Rilevazione iniziale | Rilevazione post-remediation | Time to Remediate / Note |
| :--- | :---: | :---: | :--- |
| **CodeQL Code Scanning** | 48 alert (`1 High`, `39 Medium`, `8 Note`) | **47 alert (`0 High`, `39 Medium`, `8 Note`)** | **< 24 ore** per l'alert `High` (`java/path-injection`) |
| **Dependabot Alerts** | 1 alert (`1 High`) | **0 Open** (`1 Closed`) | **< 24 ore** tramite merge della **PR #1** |
| **Secret Scanning** | 0 alert | **0 Open** | Nessun segreto esposto rilevato nel repository |

---

## 3. Analisi dei Risultati e Interventi Effettuati

### 3.1 Gestione delle dipendenze (Dependabot)
- **Segnalazione e intervento:** Dependabot ha individuato **1 vulnerabilità `High`** (*Spring Security Does Not Enforce Password Length*) su `org.springframework.security:spring-security-crypto` (`6.2.5`). L'alert è stato risolto in meno di 24 ore integrando la **Pull Request #1** (aggiornamento a `6.3.8`) dopo il superamento dei test JUnit nella pipeline CI/CD, portando gli alert a **0 Open**.

### 3.2 Analisi statica del codice (CodeQL)
- **Vulnerabilità High risolta (`ResumeServiceImpl.java:184`):** CodeQL ha rilevato **1 alert `High`** (`java/path-injection` / CWE-22, *Uncontrolled data used in path expression*) dovuto all'uso diretto di `file.getOriginalFilename()` nella costruzione del percorso di upload. Il metodo `saveResumeFile` è stato messo in sicurezza estraendo il solo nome base tramite `Paths.get(originalFilename).getFileName()`, rifiutando sequenze `..`, `/` e `\` e verificando dopo `toAbsolutePath().normalize()` che il percorso finale ricada strettamente nella directory `uploads`. Dopo il push, la pipeline ha superato il quality gate CodeQL e l'alert risulta chiuso nella tab **`Security` > `Code scanning`**.
- **Alert residui (`39 Medium`, `8 Note`):** Riguardano principalmente *Log Injection* (`38 Medium`) nei log SLF4J, *Information exposure through an error message* (`1 Medium` in `ResumeController.java:59`) e segnalazioni di qualità del codice (`8 Note`). Tali alert non bloccano la build (come deciso e descritto dalla `Security Policy`), ma sono stati documentati come possibili miglioramenti futuri.

---

## 4. Security Policy

La **Security Policy** completa del repository è definita e consultabile nella sezione dedicata di GitHub (**tab `Security` > `Policy`**).