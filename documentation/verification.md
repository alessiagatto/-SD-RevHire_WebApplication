# Report sulla Verifica Formale (JML / OpenJML) – RevHire WebApplication

Questo documento illustra la configurazione di **OpenJML**, le specifiche formali (**JML**) introdotte nello strato di servizio e i risultati ottenuti mediante verifica statica (**ESC**) e a runtime (**RAC**) per **RevHire WebApplication**.

---

## 1. Verification Setup

La verifica formale è stata condotta con **OpenJML 21.0.29** concentrando l'analisi solo su tre classi di servizio, poichè esse racchiudono la logica applicativa principale (`AuthServiceImpl`, `JobServiceImpl`, `ApplicationServiceImpl`, per un totale di **23 metodi e 3 costruttori**), presenti in `src/main/java/com/RevHire/service/impl/`.

- **Gestione di Lombok (`delombok`):** Poiché OpenJML non interpreta il codice generato a tempo di compilazione da Lombok, i sorgenti sono stati preventivamente espansi tramite `delombok` prima dell'esecuzione delle verifiche (i sorgenti delombokati sono presenti nella cartella `verification-contracts/src-delomboked`).
- **Ambito e configurazione ESC/RAC:** L'analisi statica **ESC** è stata circoscritta ai soli metodi annotati dei tre service tramite il flag `--method`, evitando che il solver tentasse di dimostrare anche metodi ausiliari o classi non contrattualizzate; il comando completo utilizzato è riportato in `documentation/jml-logs/03-esc-finale-26-elementi.txt`. È stato adottato `--nullable-by-default` perché la politica predefinita non-null di OpenJML entra in conflitto con i riferimenti nullabili tipici di Java/Spring e con i tipi generici non annotati delle librerie esterne. Il comportamento delle dipendenze (getter/setter, repository Spring Data JPA, `Optional`, `PasswordEncoder` e `Stream`) è stato modellato tramite contratti separati in `verification-contracts/` (in particolare nella sottocartella `verification-contracts/src-delomboked/specs/`), così da fornire al dimostratore garanzie su valori di ritorno ed effetti collaterali senza introdurre `assume` nel codice applicativo. La verifica dinamica **RAC** è stata infine eseguita tramite le suite di test unitari JUnit/Mockito dei rispettivi service, contenute in `src/test/java/com/RevHire/service/impl/`, poiché tali classi non dispongono di un `main` autonomo e i test consentono di esercitare sia i flussi normali sia i casi d'errore.
---

## 2. Specifications Added

Sulle classi selezionate, nei file indicati sopra in `src/main/java/com/RevHire/service/impl/`, sono stati introdotti contratti formali secondo il principio del *Design by Contract* (senza ricorrere ad `assume` nei service):

- **Invarianti di classe (`invariant`):** Per garantire che tutte le dipendenze iniettate nei service (repository ed encoder) siano sempre non nulle.
- **Precondizioni, postcondizioni ed eccezioni (`requires`, `ensures`, `signals_only`):** Per verificare vincoli sui parametri in ingresso, proprietà garantite sui valori restituiti o sullo stato delle entità e dichiarazione esplicita delle eccezioni ammesse.
- **Asserzioni interne (`assert`):** Per verificare la logica di business sui seguenti metodi.

| Metodi | Proprietà verificate |
|---|---|
| `registerUser` | Codifica effettiva della password prima del salvataggio |
| `login`, `resetPassword`, `updatePassword` | Password memorizzata diversa dal valore in chiaro |
| `createJob` | Associazione corretta dell'employer, stato iniziale `OPEN` e `active == true` |
| `closeJob` | Transizione a stato `CLOSED` con disattivazione (`active == false`) |
| `toggleJobStatus` | Coerenza tra stato (`OPEN`/`CLOSED`) e flag `active` |
| `updateJob` | Aggiornamento coerente dei campi modificati dell'annuncio |
| `applyJob` | Integrità dei dati della candidatura e stato iniziale `APPLIED` |
| `withdrawApplication` | Aggiornamento a stato `WITHDRAWN` e registrazione della motivazione |
| `updateStatus` | Applicazione dello stato richiesto sulla candidatura |
| `addEmployerNotes` | Corretta associazione tra candidatura, employer e testo della nota |

---

## 3. Risultati ESC

- **Prima esecuzione:** L'Extended Static Checker ha rilevato un difetto reale in `closeJob` (l'annuncio veniva impostato su `CLOSED` lasciando però `active = true`), diversi possibili dereferenziamenti di valori nulli (`PossiblyNullDeReference`) e segnalazioni `ExceptionList` su 5 metodi (`createJob`, `closeJob`, `deleteJob`, `withdrawApplication`, `addEmployerNotes`), poiché il contratto iniziale di `Optional.orElseThrow` ammetteva qualsiasi eccezione a fronte di metodi che dichiaravano solo `RuntimeException`.
- **Interventi:** È stato corretto `closeJob` (in `src/main/java/com/RevHire/service/impl/JobServiceImpl.java`) impostando `active = false`, precisata la nullabilità nei contratti e nei log, sostituito `Long.equals` con `Objects.equals` e aggiunto `signals_only RuntimeException` sul contratto di `orElseThrow`, definito in `verification-contracts/src-delomboked/specs/java/util/Optional.jml`.

---

## 4. Risultati RAC

- **Prima esecuzione:** In una verifica preliminare, il Runtime Assertion Checker aveva individuato **3 assert violati** (oltre a disallineamenti su valori nulli, eccezioni attese e mock), come riportato in `documentation/jml-logs/01-rac-preliminare-prima-delle-correzioni.txt`: `resetPassword` e `updatePassword` salvavano la password in chiaro anziché codificarla, mentre `closeJob` manteneva `active = true`.
- **Interventi:** Sono stati aggiornati `resetPassword` e `updatePassword` (in `src/main/java/com/RevHire/service/impl/AuthServiceImpl.java`) per codificare sempre la nuova password tramite `passwordEncoder` (adeguando `updatePassword` per gestire sia hash BCrypt sia eventuali vecchie password in chiaro), aggiornati i test che si aspettavano valori in chiaro e aggiunto un test specifico su BCrypt, in `src/test/java/com/RevHire/service/impl/AuthServiceImplTest.java`.

---

## 5. Esito della Verifica

| Strumento | Prima | Dopo |
|---|---|---|
| **OpenJML ESC** | Segnalazioni su `closeJob`, nullabilità ed `ExceptionList` | **26/26 elementi `Valid`** (0 `Invalid`, 0 timeout) |
| **OpenJML RAC** | 3 `assert` violati in verifica preliminare | **29 test superati**, **0 `assert` violati**, 0 pre/postcondizioni false |
| **Suite Maven** | — | `mvn clean test`: **160 test superati** |

Le evidenze dell'esito finale si trovano in `documentation/jml-logs/03-esc-finale-26-elementi.txt` per ESC e in `documentation/jml-logs/02-rac-finale-test.txt` per RAC, mentre la suite Maven è eseguibile con `mvn clean test` dalla radice del progetto.

---

## 6. Lezioni Apprese

L'applicazione combinata di ESC e RAC ha permesso di individuare difetti funzionali reali (password non codificate e stato incoerente in chiusura annuncio) che erano sfuggiti ai soli test unitari tradizionali. Le principali difficoltà hanno riguardato l'integrazione di OpenJML con framework reali (espansione con `delombok`, gestione della nullabilità sui tipi generici e modellazione dei contratti delle dipendenze esterne in `verification-contracts/`). Va infine evidenziato che i risultati di RAC valgono per i percorsi e i dati esercitati dai test (dove repository ed encoder sono mock), mentre la validità delle prove ESC poggia sulle assunzioni dichiarate per le dipendenze esterne e sulle lambda passate a `orElseThrow` (che ESC non ispeziona internamente).