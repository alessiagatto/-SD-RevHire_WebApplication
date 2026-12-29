# Verifica formale con JML e OpenJML – RevHire WebApplication

## 1. Verification Setup

La verifica è stata svolta con **OpenJML 21.0.29** su tre service, che contengono la logica principale: `AuthServiceImpl`, `JobServiceImpl` e `ApplicationServiceImpl` (**23 metodi e 3 costruttori**). Si trovano in `src/main/java/com/RevHire/service/impl/`.

Il progetto usa Spring e Lombok, quindi è servita una preparazione:

| Problema | Soluzione |
|---|---|
| OpenJML non vede il codice generato da Lombok | Sorgenti espansi con `delombok` |
| Molti riferimenti possono essere null | Opzione `--nullable-by-default`; regola non-null solo nei tre service |
| Repository e librerie non hanno codice analizzabile | Contratti JML separati per repository, entità, `Optional`, `Stream` e `PasswordEncoder` |
| I service non hanno un `main` | RAC eseguito con i test JUnit/Mockito |

Sorgenti espansi e contratti sono in `verification-contracts/src-delomboked/`. Si riferiscono alla versione del Lab 5 (commit `f435003`), precedente alle modifiche dei laboratori successivi.

## 2. Specifications Added

- **Invarianti:** in tutti e tre i service, le dipendenze iniettate non sono mai null (12 invarianti).
- **Contratti** (`requires`, `ensures`, `signals_only`): parametri obbligatori non null, risultato non null dove previsto, solo `RuntimeException` come eccezione. Sono in `resetPassword`, `updatePassword`, `createJob`, `closeJob`, `applyJob` e `withdrawApplication`.
- **Asserzioni** (`assert`): controllano la logica prima del salvataggio.

| Metodo | Proprietà controllata dagli `assert` |
|---|---|
| `resetPassword`, `updatePassword` | La password salvata è diversa da quella in chiaro |
| `createJob` | Employer corretto, stato `OPEN`, annuncio attivo |
| `closeJob` | Stato `CLOSED`, annuncio non attivo |
| `withdrawApplication` | Stato `WITHDRAWN`, motivazione registrata |

Nei metodi senza contratto esplicito, ESC controlla comunque i possibili errori sui null e il rispetto dei contratti delle dipendenze.

## 3. ESC Results

**Problemi trovati**
- `closeJob` impostava `CLOSED` ma lasciava `active = true`: era un bug reale.
- Possibili accessi a valori null.
- Segnalazioni `ExceptionList` su 5 metodi, perché il contratto di `orElseThrow` ammetteva qualsiasi eccezione.

**Correzioni**
- Aggiunto `setActive(false)` in `closeJob`.
- Indicati i parametri che possono essere null e sostituito `Long.equals` con `Objects.equals`.
- Aggiunto `signals_only RuntimeException` al contratto di `orElseThrow`.

## 4. RAC Results

**Problemi trovati:** 3 `assert` violati, anche se i 28 test passavano.
- `resetPassword` e `updatePassword` salvavano la password in chiaro.
- `closeJob` lasciava l'annuncio attivo.

**Correzioni**
- Le nuove password vengono sempre codificate con `passwordEncoder`.
- `updatePassword` riconosce sia gli hash BCrypt sia le vecchie password in chiaro.
- Aggiornati i test che si aspettavano la password in chiaro e aggiunto un test su BCrypt.

## 5. Verification Success

| Strumento | Prima | Dopo | Log |
|---|---|---|---|
| ESC | Segnalazioni su `closeJob`, null ed eccezioni | **26/26 `Valid`** | [ESC finale](jml-logs/03-esc-finale-26-elementi.txt) |
| RAC | 3 `assert` violati | **29 test superati, 0 violazioni** | [prima](jml-logs/01-rac-preliminare-prima-delle-correzioni.txt), [dopo](jml-logs/02-rac-finale-test.txt) |

Nessuna specifica risulta fallita nelle esecuzioni finali. I risultati hanno però dei limiti:
- **ESC** si fida dei contratti scritti per le dipendenze. Sulla versione finale non è stato completato il controllo `--check-feasibility`, che esclude assunzioni in contraddizione tra loro.
- **RAC** vale solo per i casi eseguiti dai test, dove repository ed encoder sono mock.

## 6. Lessons Learned

- I test possono passare anche con un bug: alcuni si aspettavano proprio la password in chiaro.
- ESC e RAC si completano: il primo analizza il codice senza eseguirlo, il secondo controlla esecuzioni reali.
- In un progetto Spring la parte più difficile è descrivere a OpenJML ciò che non vede: Lombok, repository e librerie.