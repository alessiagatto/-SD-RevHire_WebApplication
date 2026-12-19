# Microbenchmarking con JMH

## Obiettivo e struttura
Sono stati misurato con JMH 1.37 i componenti core di RevHire e verificato l'effetto di un'ottimizzazione. I benchmark si trovano nel modulo Maven `benchmark/`, separato dall'app (che installa nel repository locale con `mvn install`), in modo da mantenere una separazione tra applicazione e test.

## Metodi misurati e perché
| Benchmark | Metodo | Motivo |
|---|---|---|
| `JobSearchBenchmark` | `getAllOpenJobs`, `searchJobs` (filtro sul titolo) | Query più usata dal job seeker, cresce col numero di job |
| `PasswordBenchmark` | `AuthServiceImpl.login`, `registerUser` | Hashing BCrypt, il punto più lento del login |
| `ResumeHtmlBenchmark` | `generateResumeHtml` | Primo passo del download del CV |
| `ResumePdfBenchmark` | HTML → PDF (`PdfRendererBuilder`, come in `ResumeController`) | Secondo passo del download del CV |

Ogni `@Setup` verifica che il risultato sia corretto (numero di job attesi, HTML con gli elementi giusti, header `%PDF`), così non si misura una cosa sbagliata. I metodi restituiscono il risultato per evitare la dead code elimination.

## Configurazione
Modalità `AverageTime`, un `@Param` per variare il carico (job: 100/1.000/10.000; BCrypt: strength 10 reale e 12; voci del CV: 5/50/500; PDF: 5/25/100).

| Benchmark | Warm-up | Misure | Fork |
|---|---|---|---|
| Job, HTML | 5 × 1 s | 10 × 1 s | 3 |
| Password | 5 × 2 s | 10 × 2 s | 3 |
| PDF | 3 × 2 s | 5 × 2 s | 2 |

Job su H2 in memoria, repository finto per BCrypt. Macchina: MacBook Air (Apple Silicon), OpenJDK 21, in carica e senza altre app.

## Risultati (prima → dopo)
I risultati dettagliati sono disponibili in `benchmark/` sia per l'analisi **before** che per quella **after**. Qui è stata riportata una tabella con i principali risultati.
| Benchmark | Prima | Dopo |
|---|---|---|
| `getAllOpenJobs` (100/1.000/10.000) | 0,33 / 2,13 / 23,9 ms | 0,047 / 0,33 / 2,7 ms |
| `searchJobsByTitle` | 0,17 / 0,89 / 8,8 ms | 0,071 / 0,55 / 5,5 ms |
| `login` (strength 10 / 12) | 69 / 279 ms | 68 / 274 ms |
| `generateResumeHtml` (500) | 57,9 µs | 58,5 µs |
| `htmlToPdf` (100) | 5,7 ms | 6,1 ms (rimisurato isolato) |

## Analisi e miglioramenti
- **Ottimizzazione applicata.** `getAllOpenJobs` e `searchJobs` caricavano le entità `Job` complete e le convertivano in DTO in Java. Ora `JobRepository` usa una query con proiezione diretta (`SELECT new JobDTO(...) ... JOIN j.employer`) che legge solo 8 colonne. Risultato: da 6 a 9 volte più veloce su `getAllOpenJobs` e da 1,6 a 2,4 su `searchJobs`, con barre d'errore non sovrapposte. Lo stesso schema è stato applicato a candidature e preferiti, che non sono stati misurati.
- **BCrypt.** È stato scelto di non ottimizzarlo preferendo mantenere la sicurezza rispetto ad un possibile miglioramento di performance. 
- **Controlli.** I benchmark non toccati (`Password`, `ResumeHtml`, `ResumePdf`) sono invariati entro l'errore: le condizioni di misura erano stabili. Un punto del PDF (100 voci) è uscito a 8,1 ± 7,0 ms per rumore; rimisurato da solo: 6,1 ± 0,25 ms.
- **Tentativo scartato.** Nell'HTML del CV è stato pre-dimensionato lo `StringBuilder` e usato elenchi `<ul><li>` al posto dei paragrafi `<p>` (esempio semplificato, `n` = numero di voci):
```java
// prima
for (ResumeEducation e : educations)
    html.append("<p><b>").append(e.getDegree()).append("</b></p>");
// dopo (StringBuilder con capacità 512 + n * 80)
html.append("<ul>");
for (ResumeEducation e : educations)
    html.append("<li><b>").append(e.getDegree()).append("</b></li>");
html.append("</ul>");
```

HTML più veloce ma PDF più lento, il download del CV peggiorava, quindi annullato. Risultati in `benchmark/results/results_esperimento_html.json`.

## Conversione dei test con JU2JMH
Con JU2JMH è stato convertito `JobServiceImplTest` e `ResumeServiceImplTest` in modalità `--ju-runner-benchmark` (la modalità `--tailored-benchmark` non ha riconosciuto i test JUnit 5), in quanto sono le uniche in cui il codice testato fa lavoro reale (mapping dei DTO, costruzione dell'HTML), nonostante siano state già convertite tramite JMH. Il tool genera un benchmark per ogni test (21): ne sono stati tenuti 2 su 3 legati alle funzioni misurate a mano (il terzo copre getEmployerJobsSorted) ed è stato aggiunto un controllo nel `@Setup`, perché il launcher di JUnit non segnala i test falliti. Configurazione: 3 warm-up e 5 misure da 2 s, 2 fork.

| Test eseguito | Tempo |
|---|---|
| `searchJobsPassesFiltersAndMapsDtos` | 0,252 ± 0,059 ms |
| `sortedBranchesNameRecentDefault` | 0,289 ± 0,033 ms |
| `generateHtmlAllSectionsAndErrors` | 0,448 ± 0,032 ms |

Ogni valore include l'avvio del test via JUnit e la creazione dei mock: `generateResumeHtml` isolato costa meno di 1 µs con poche voci, quindi il test è oltre due ordini di grandezza più lento, e con i repository finti non si misura il database. Questi benchmark servono come controllo di regressione dei test, non per ottimizzare. Con 1 solo warm-up lo stesso test risultava a 2,9 ms: il warm-up conta.

## Limiti
Tempi a JVM calda (la prima conversione PDF reale è più lenta), database in memoria invece di Oracle, una sola macchina. I valori assoluti contano meno del confronto prima/dopo.




