# Teatro Sicuro · Registro Moderate del 21 dicembre 2026

**33 delle 89 voci tecniche hanno almeno un riscontro pertinente (37,1%).** Includendo le miste si arriva a 53 su 146 (36,3%). Queste percentuali misurano la presenza di evidenze iniziali. Nessuna voce è stata dichiarata integralmente soddisfatta in questa ricognizione. Il funzionamento di una singola misura non chiude l’intero controllo.

| Ambito prevalente | Totale | Riscontri parziali | Senza prova sufficiente | Lacuna osservata¹ | Perimetro o gestore |
|---|---:|---:|---:|---:|---:|
| [Tecnico](#tecnici) |89|33|32|1|23|
| [Misto](#misti) |57|20|29|0|8|
| [Organizzativo e fisico](#organizzativi) |141|21|99|0|21|
| Totale |287|74|160|1|52|

¹ Stato primario per riga. Anche i riscontri parziali possono contenere lacune, come il ripristino ancora incompleto. “Da documentare” significa cercare la prova e realizzare la misura se assente. “Perimetro/gestore” richiede decisione o attestazione, senza esclusione automatica. Per gli aspetti organizzativi consultare anche le 57 righe miste. Le 18 politiche di famiglia possono essere sezioni di un unico manuale.

## Diario delle verifiche · 21 dicembre 2026

IR indica la riga dell’Excel IriusRisk storico. I riferimenti NIST includono anche associazioni tecniche del progetto. Ogni esito riguarda soltanto la prova descritta. Per gli aggiornamenti aggiungere data, modifica, evidenza, esito e attività residua senza sovrascrivere le prove precedenti. Chiedere prima di qualsiasi modifica a Keycloak.

| NIST | IR | Modifica o prova | Esito e attività residua |
|---|---|---|---|
| CM-7, AC-6 | 135 | Full Scope Allowed OFF, ruoli espliciti e rimozione manuale del ruolo predefinito dal service account. | Implementazione verificata, dettagli sotto. Provare dashboard e dinieghi. |
| AC-3, AC-6 | — | Recupero UMA dopo cancellazione accidentale durante aggiornamento client. | 13 risorse e 18 policy ripristinate. Verificare anche le decisioni per profilo. |
| IA-2(1), IA-2(2) | — | Controllati i due profili del personale. | Aperto. Verificare obbligo MFA Google e percorsi locali senza modificare il realm. |
| AC-7, AC-12, SC-23 | 45, 177, 193 | Soglia 30, SSO 1800 s, token 300 s, callback specifico. | Configurazione osservata. Restano prove di blocco, logout e revoca. |
| AU-2, AU-11, AU-12 | — | Eventi utente e amministrativi attivi. Scadenza eventi impostata a sette giorni. | Verificare campioni ed eliminazione, coprire altre fonti. |
| SC-8, SC-8(1), SC-18 | 99 per gli header | TLS e sei header sulla home, senza duplicazioni. | Verificare altri percorsi e dipendenze da unsafe-inline. |
| AC-4, SC-7 | 82 per PostgreSQL | [Controllo reti](../ops/check-networks.py) superato su 12 reti Docker, membri e flag internal. | Provare separatamente i flussi negati e le uscite. |
| IA-5, AC-6 | — | [Prova AppRole](../ops/check-vault.sh) con token separato. Credenziale DB emessa e ruolo assente dopo revoca. | Verificare rinnovo e continuità del pool Spring alla scadenza. |
| SI-10, SA-11 | — | Report Surefire esistente, tre casi superati su quantità e CORS. | Estendere i test a concorrenza e autorizzazioni. |
| CP-9, CP-9(1), CP-9(8), CP-10 | 124 per PostgreSQL | [Ripristino isolato](../ops/restore-check.sh) di entrambi i DB e [verifica dei file](../ops/check-backup-files.sh) su due copie. | Evidenza parziale. Mancano recupero coordinato e prova periodica. |

### Backup e continuità

- **20261221T104156Z** · Sei file validi. Entrambi i DB ripristinati in container temporanei senza rete, senza proprietari e ACL. Confermate 13 risorse e 18 policy UMA. Vault assente.
- **20261220T192425Z** · Sette file validi, incluso archivio Vault leggibile. Il dump Keycloak contiene zero righe nelle tabelle delle risorse e policy UMA. Non usarlo da solo per ripristinare lo stato attuale.
- I controlli locali verificano SHA-256, decifratura e formato di base. Non attestano autenticità del manifesto o recupero di LDAP, ruoli o Vault. Nessun dato decifrato salvato dal controllo dei file.
- **Prossima prova** · Concordare finestra per copia coerente con Vault offline come previsto dallo script. Conservare le copie esistenti. Ripristinare in ambiente isolato anche ruoli, permessi, LDAP e Vault, controllare ordini e autorizzazioni e registrare tempi. Nessun arresto autorizzato da questo registro.

## Ordine di lavoro concordato

1. [Tecnici](#tecnici) · 89 voci in ordine di registro, incluse le estensioni.
2. [Misti](#misti) · 57 voci.
3. [Organizzativi e fisici](#organizzativi) · 141 voci.

La prossima prova di backup descritta sopra è rinviata alla trattazione dei relativi controlli. Le voci tecniche che richiedono decisioni o autorizzazioni restano aperte senza bloccare le altre.

### AC-2(1) · Gestione automatizzata degli account

[Requisito NIST](https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-53r5.pdf#page=47). Individuare i meccanismi automatici che supportano la gestione degli account e provarli per le categorie selezionate. Non impone la sincronizzazione periodica LDAP.

- Lettura del realm biglietteria. Registrazione abilitata, ruolo iniziale utente_base, Google attivo. Il flusso standard di primo accesso include Create User If Unique come alternativa. Non è stato eseguito un primo accesso reale.
- Provider LDAP attivo con importazione e modalità WRITABLE. fullSyncPeriod e changedSyncPeriod valgono entrambi -1. Nessuna sincronizzazione periodica configurata. Non si può dedurre da questo solo dato come siano gestite disabilitazioni e cache.
- Credenziali tecniche PostgreSQL gestite da Vault. Emissione e revoca provate con token separato, come riportato nel diario.
- Esito parziale. Con identità di prova autorizzata verificare creazione, ruolo iniziale senza privilegi amministrativi, assenza di duplicazione al secondo login e comportamento dopo disabilitazione alla fonte. Nessuna modifica alle identità esistenti.
### Famiglia AC · primo ciclo tecnico del 21 dicembre

| Controlli | Riscontro | Resta da verificare |
|---|---|---|
| AC-2(2), AC-2(3) | Vedi conteggio dei ruoli PostgreSQL sotto. Nessun account modificato. | Individuare eventuali account temporanei ed emergenziali e concordare durata e criteri prima di automatizzare la disabilitazione. |
| AC-2(4) | Eventi amministrativi abilitati. Nessun evento USER nella lettura aggregata del realm. | Eseguire ciclo con identità di prova autorizzata e verificare autore, operazione, tempo ed esito. |
| AC-3 | Rimosso accesso anonimo generico ai componenti. GET lista spettacoli limitato ai tre ruoli delle dashboard che lo usano. Altri componenti negati. | Provare dashboard reali e separazione per proprietario degli acquisti. |
| AC-6(10) | POST creazione spettacoli e repliche richiede admin e UMA. POST aggiunta biglietti richiede operatore_botteghino e UMA. | Confermare la matrice con i ruoli reali dopo rilascio. Nessun privilegio implicito di botteghino per admin. |
| AC-12 | Timeout di inattività Spring esplicitato a 30 minuti nel profilo dev, pari al valore SSO osservato. | Misurare scadenza effettiva delle due sessioni dopo rilascio. |

**Prove locali** · [SecurityConfig](../src/main/java/com/teatro/sicuro/biglietteria/config/SecurityConfig.java) e [AccessControlTests](../src/test/java/com/teatro/sicuro/biglietteria/AccessControlTests.java). Maven offline con `mvn -o test`, 10 nuovi casi MockMvc e 3 casi HardeningTests superati. Catena Spring reale con endpoint di prova, identità e risposte UMA simulate. Mockito configurato in modalità subclass per i test senza aggancio dinamico alla JVM. Test integration esclusi dal profilo predefinito. Sorgenti aggiornati, container non ridistribuiti. Le misure restano parziali e i conteggi non cambiano.

## Verifica successiva · Keycloak

- **IriusRisk, riga 135, C-KEYCLOAK-CNT-08 — Limit client token scopes.** L’export storico riporta Implemented e Not tested. La lacuna della [verifica 10](10_riscontro_nist.csv) è stata corretta nel laboratorio. Full Scope Allowed OFF, mappature esplicite, simulazioni per 13 utenti. Dopo la rimozione di default-roles-biglietteria dal solo service account, token simulato con solo uma_protection e nuova lettura riuscita della Protection API con credenziali client. Restano da provare le dashboard e i dinieghi con sessioni utente reali.
- **Moderate.** Mapping IriusRisk CM-7, evidenza aggiuntiva per AC-6. Nessuno dei due controlli è chiuso integralmente. Durante la modifica iniziale sono state cancellate e poi recuperate da copia cifrata 13 risorse e 18 policy UMA. Inventario ricontrollato.
- **IA-2(1) e IA-2(2).** Admin e operatore hanno Google collegato e una credenziale password locale. Direct Access Grants attivo sul client. Nessuna prova che la password da sola consenta l’accesso. Verificare obbligo MFA Google, login locale, flussi diretti e recupero prima di chiudere. Nessuna modifica MFA.

### E · Riesame delle misure tecniche già realizzate

Le cinque righe seguenti correggono il censimento. Non rappresentano nuove installazioni. Per il preventivo distinguere il tempo di prova dal tempo di sviluppo.

| ID | Già presente | Lavoro residuo |
|---|---|---|
| AC-6(1) | [Policy Vault](../vault/policies/biglietteria-policy.hcl) con lettura limitata a due percorsi. Account tecnico Keycloak privo di ruoli amministrativi. | Verificare permessi effettivi su console, log e gestione delle policy anche con utenti non autorizzati. |
| IA-5(1) | PostgreSQL usa scram-sha-256 come password_encryption e [regole di rete](../ops/pg_hba.conf) con SCRAM e TLS. | Verificare requisiti per utenti umani. Il realm non espone una passwordPolicy esplicita, senza conclusioni sui default o sui fornitori. |
| IA-6 | Verificato campo password mascherato nella pagina di login reale. | Verificare recupero, messaggi di errore e altri canali. |
| SC-10 | Nginx attivo con keepalive_timeout 65 s e timeout header e invio 10 s. PostgreSQL interrompe sessioni inattive in transazione dopo 1 min. | Provare la disconnessione sui canali previsti. Il limite DB riguarda solo transazioni aperte. |
| CP-10(2) | PostgreSQL fsync e synchronous_commit attivi. [Acquisti](../src/main/java/com/teatro/sicuro/biglietteria/service/AcquistoServiceImpl.java) transazionali. | Provare recupero degli acquisti dopo guasto. archive_mode off, nessuna prova di ripristino puntuale. |

**AC-2(2) e AC-2(3) · verifica ancora aperta.** Nel DB applicativo 252 ruoli con prefisso v-, tutti con LOGIN, nessun superutente. 251 password scadute e una valida. Nessuna sessione di questi ruoli nel campione. Il prefisso da solo non prova la provenienza. [VALID UNTIL](https://www.postgresql.org/docs/15/sql-createrole.html) riguarda la password. Ricostruire origine e ciclo di revoca prima di qualsiasi intervento. Non equiparare le credenziali tecniche a tutti gli account temporanei o di emergenza.

**Riconciliazione IriusRisk.** Le due lacune storiche fra le 29 righe Implemented, 135 e 193, hanno ora riscontro configurativo sul client. Conservare il CSV storico. Non contare gli stati IriusRisk come controlli NIST completati.

## Metodo e limiti

Base di lavoro al commit 0047e2b con modifiche locali incluse. Confronto esatto tra colonna G del secondo foglio del [file originale](../src/main/resources/sp800-53b-control-baselines.xlsx) e [registro 09](09_baseline_moderate.csv). Ogni ID, incluse le estensioni, pesa uno. La colonna IR riporta righe Excel storiche del mapping 09, senza attribuire credito automatico. I sette ID supplementari non entrano nel conteggio.

La classificazione per attività prevalente è una scelta di progetto. Tecnico indica una misura verificabile soprattutto su sistema o configurazione, misto richiede anche una decisione o un processo, organizzativo comprende governance, personale, contratti e verifiche fisiche demandate alla sede. Anche una misura classificata tecnica può richiedere parametri approvati. Nessuna intervista, verifica fisica o prova distruttiva. Non sono stati verificati tutti i percorsi, i fornitori o i processi fuori dal repository. Le azioni sono sintesi operative da integrare con il testo completo e i parametri organizzativi.

Riferimenti ufficiali per [controlli SP 800-53 Rev. 5](https://doi.org/10.6028/NIST.SP.800-53r5), [baseline e adattamento SP 800-53B](https://doi.org/10.6028/NIST.SP.800-53B) e [verifiche SP 800-53A Rev. 5](https://doi.org/10.6028/NIST.SP.800-53Ar5). Per chiudere una riga registrare requisito e parametri, responsabile, metodo, atteso, osservato, data, versione, prova e decisione. Per ereditare una misura serve evidenza del gestore.

## Riscontri e fonti

- **K · Keycloak, lettura del realm attivo**. Eventi utente e amministrativi abilitati, eventsExpiration 604800 s, ssoIdleTimeout 1800 s, accessTokenLifespan 300 s, bruteForceProtected vero e failureFactor 30. Client biglietteria con callback esatto e Full Scope Allowed disattivato, verifica successiva alla rimozione dei ruoli predefiniti dal service account superata. Flussi OTP condizionali presenti, imposizione per profilo non dimostrata.
- **N · Nginx**. Test di sintassi riuscito, GET / HTTPS 200 con sei header senza duplicati sulla home. CSP con unsafe-inline. [Configurazione](../nginx/nginx.conf) righe 8, 27, 55–62 e 92. Log con tempo, metodo, percorso e stato. Limite 10 richieste/s per IP con burst 20.
- **L · Canali**. GET / con CA del laboratorio riuscito, verifica certificato 0. Vista pg_stat_ssl del DB applicativo con due sessioni di rete TLS 1.3 e una sessione locale senza TLS al momento della lettura. [Profilo applicativo](../src/main/resources/application-dev.yml) con verify-full e LDAPS. Nessuna conclusione sulle tratte non campionate.
- **D · Infrastruttura**. Dieci servizi in esecuzione. [Compose](../docker-compose.yml) definisce reti interne, binding locali, rotazione log, immagini con digest e filesystem applicativo in sola lettura. Configurazioni dichiarate, non tutte verificate nei container.
- **S · Spring**. [SecurityConfig](../src/main/java/com/teatro/sicuro/biglietteria/config/SecurityConfig.java) righe 84–116 con eccezioni pubbliche, UMA, CSRF, OIDC e logout. [Servizio acquisti](../src/main/java/com/teatro/sicuro/biglietteria/service/AcquistoServiceImpl.java) con transazioni. Nessuna prova completa di autorizzazione per oggetto.
- **! · SI-11**. [AcquistoController](../src/main/java/com/teatro/sicuro/biglietteria/controller/AcquistoController.java#L151) espone il messaggio di errore nella query. Codificare l’URL non oscura i dati.
- **V · Credenziali**. Vault inizializzato e aperto. [Init](../vault/init.sh) prevede AppRole e credenziali DB 12/24 ore. [Certificati](../ops/certificati.sh) e mount esterni. Rimozione chiave dall’indice Git in attesa di commit, rotazione e ritiro storico da provare.
- **B · Backup**. [Script](../ops/backup.sh) per dump di due DB, ruoli e LDAP, Vault opzionale offline, cifratura CMS e checksum. Ripristino isolato dei due DB riuscito sulla copia del 21 dicembre. Dettagli nel diario.
- **H · Test**. [HardeningTests](../src/test/java/com/teatro/sicuro/biglietteria/HardeningTests.java) con report Surefire preesistente, tre casi superati su quantità −1 e 0 e origini CORS. Non rieseguiti. Nessuna deduzione sui test end-to-end.
- **J · Git**. Cronologia locale e modifiche versionabili, nessuna verifica delle regole remote.
- **F · Progetto**. [Flussi](01_dfd_trust_boundaries.md) e [impatto FIPS 199](06_classificazione_dati_fips199.md).
- **G · Identità federata**. [Verifica Google](08_verifica_google_oidc.md) storica, senza nuova autenticazione.
- **R · Analisi**. [Riscontro precedente](10_riscontro_nist.md) e [guida proposta](11_guida_implementazione.md). Evidenze di pianificazione, non di approvazione.


## Tecnici


### Tecnici · AC

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AC-2(1) | Automated System Account Management | Indizio parziale K/V | Provare primo accesso, ruolo iniziale e revoca su identità di test. Vedi diario. | — |
| AC-2(2) | Automated Temporary and Emergency Account Management | Da documentare  | Definire la scadenza degli account temporanei e di emergenza e provarne la disattivazione oltre ai ruoli DB. | — |
| AC-2(3) | Disable Accounts | Da documentare  | Disabilitare account scaduti, inattivi o orfani entro tempi approvati. Testare la sincronizzazione LDAP. | — |
| AC-2(4) | Automated Audit Actions | Indizio parziale K | Verificare che creazione, variazione e disattivazione producano eventi con autore ed esito. | — |
| AC-3 | Access Enforcement | Indizio parziale S | Provare la matrice ruolo, operazione e singolo ordine con due utenti. Verificare anche i componenti pubblici. | 45 |
| AC-4 | Information Flow Enforcement | Indizio parziale D | Descrivere i flussi ammessi tra reti e verificare il blocco dei collegamenti estranei. | — |
| AC-6(1) | Authorize Access to Security Functions | Indizio parziale E| Limitare console, log e funzioni di sicurezza ai ruoli designati e testare i dinieghi. | — |
| AC-6(9) | Log Use of Privileged Functions | Indizio parziale K | Correlare eventi amministrativi Keycloak con operazioni privilegiate di host, DB e Vault. | — |
| AC-6(10) | Prohibit Non-privileged Users from Executing Privileged Functions | Indizio parziale S | Provare richieste dirette a funzioni amministrative da profili ordinari e verificare il diniego lato server. | — |
| AC-7 | Unsuccessful Logon Attempts | Indizio parziale K | Approvare soglia e durata del blocco. Testare il comportamento con account di laboratorio. | 56 |
| AC-8 | System Use Notification | Da documentare  | Verificare avviso e accettazione prima dell’accesso per personale e pubblico secondo il perimetro. | — |
| AC-11 | Device Lock | Perimetro/gestore  | Gestore postazioni. Imporre blocco automatico e sblocco autenticato sugli sportelli. | — |
| AC-11(1) | Pattern-hiding Displays | Perimetro/gestore  | Gestore postazioni. Nascondere i dati della schermata bloccata e acquisire una prova. | — |
| AC-12 | Session Termination | Indizio parziale K | Allineare timeout Spring e SSO. Provare scadenza e invalidazione su sessioni già aperte. | 129 |
| AC-17(1) | Monitoring and Control | Perimetro/gestore  | Se esiste accesso remoto del personale, centralizzare log, controllo e interruzione delle sessioni. | — |
| AC-17(2) | Protection of Confidentiality and Integrity Using Encryption | Perimetro/gestore  | Verificare protezione dei canali amministrativi remoti, compresa la verifica dei certificati. | — |
| AC-17(3) | Managed Access Control Points | Perimetro/gestore  | Convogliare l’amministrazione remota su punti gestiti e provare che non siano aggirabili. | — |
| AC-18(1) | Authentication and Encryption | Perimetro/gestore  | Verificare autenticazione e cifratura del Wi-Fi aziendale con rapporto del gestore. | — |
| AC-18(3) | Disable Wireless Networking | Perimetro/gestore  | Disabilitare radio wireless inutili sui dispositivi gestiti e verificare profili. | — |
| AC-19(5) | Full Device or Container-based Encryption | Perimetro/gestore  | Richiedere prova di cifratura del dispositivo mobile o del contenitore aziendale. | — |

### Tecnici · AU

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AU-3 | Content of Audit Records | Indizio parziale N | Verificare su campioni chi, cosa, quando, dove, origine ed esito. Integrare gli eventi applicativi. | — |
| AU-3(1) | Additional Audit Information | Da documentare  | Definire campi aggiuntivi come ID richiesta e ordine pseudonimizzato e provarli senza token. | — |
| AU-5 | Response to Audit Logging Process Failures | Da documentare  | Allertare su mancata scrittura dei log e provare la risposta in ambiente isolato. | — |
| AU-6(1) | Automated Process Integration | Da documentare  | Automatizzare analisi e apertura di segnalazioni per eventi anomali. | — |
| AU-6(3) | Correlate Audit Record Repositories | Da documentare  | Correlare eventi Nginx, Spring, Keycloak, Vault e DB con tempi e identificatori comuni. | — |
| AU-7 | Audit Record Reduction and Report Generation | Da documentare  | Fornire filtri e rapporti riproducibili preservando ordine e originali. | — |
| AU-7(1) | Automatic Processing | Da documentare  | Automatizzare selezione e ordinamento degli eventi per utente, intervallo ed esito. | — |
| AU-8 | Time Stamps | Indizio parziale N | Verificare precisione, fuso e sincronizzazione dei timestamp di tutti i servizi. | — |
| AU-9 | Protection of Audit Information | Da documentare  | Proteggere log e strumenti da modifica o cancellazione e segnalare tentativi non autorizzati. | — |
| AU-9(4) | Access by Subset of Privileged Users | Da documentare  | Limitare la gestione degli archivi a un sottoinsieme degli amministratori e provare il diniego. | — |
| AU-12 | Audit Record Generation | Indizio parziale K | Generare e campionare eventi su tutti i componenti previsti, incluso il ciclo degli acquisti. | 46, 48 |

### Tecnici · CM

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CM-2(2) | Automation Support for Accuracy and Currency | Da documentare  | Automatizzare il confronto tra stato reale e configurazione approvata, incluso Full Scope Allowed. | — |
| CM-7 | Least Functionality | Indizio parziale D/K | Motivare ogni porta e servizio. Disattivare console diagnostiche fuori dal profilo di manutenzione. | 135, 158, 175 |
| CM-7(2) | Prevent Program Execution | Da documentare  | Limitare l’esecuzione di programmi non autorizzati su host e container. Verificare il blocco. | — |
| CM-8(1) | Updates During Installation and Removal | Da documentare  | Aggiornare inventario a installazione, rimozione e aggiornamento tramite pipeline. | — |
| CM-8(3) | Automated Unauthorized Component Detection | Da documentare  | Rilevare componenti non autorizzati e inviare allarmi al gestore. | — |
| CM-12(1) | Automated Tools to Support Information Location | Da documentare  | Automatizzare il censimento delle posizioni di dati sensibili e verificare un rapporto. | — |

### Tecnici · CP

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CP-9(1) | Testing for Reliability and Integrity | Indizio parziale B | Eseguire periodicamente restore isolato e controllare integrità, ruoli e ordini. | — |
| CP-9(8) | Cryptographic Protection | Indizio parziale B | Decifratura provata. Proteggere il manifesto da sostituzione e dimostrare custodia separata della chiave. | — |
| CP-10(2) | Transaction Recovery | Indizio parziale E| Simulare interruzione durante acquisto e riconciliare posti, ordini e biglietti senza duplicati. | — |

### Tecnici · IA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| IA-2 | Identification and Authentication (organizational Users) | Indizio parziale S | Verificare identità univoche degli operatori locali e LDAP fino agli eventi di vendita. | — |
| IA-2(1) | Multi-factor Authentication to Privileged Accounts | Da documentare  | Imporre MFA per amministratori su realm e console pertinenti, provando che il solo primo fattore non basti. | — |
| IA-2(2) | Multi-factor Authentication to Non-privileged Accounts | Da documentare  | Imporre MFA anche agli operatori ordinari e verificare accessi locali e federati del personale. | — |
| IA-2(8) | Access to Accounts — Replay Resistant | Da documentare  | Documentare meccanismi resistenti al replay per gli account interni e verificare rifiuto del riuso. | — |
| IA-2(12) | Acceptance of PIV Credentials | Perimetro/gestore  | Stabilire se accettare credenziali federali PIV o motivare adattamento per il teatro. | — |
| IA-3 | Device Identification and Authentication | Perimetro/gestore  | Identificare i dispositivi aziendali da autenticare prima della connessione e testare rifiuto degli sconosciuti. | — |
| IA-5(1) | Password-based Authentication | Indizio parziale E| Verificare policy password, liste di valori compromessi, hashing, recupero e canali protetti su realm e LDAP. | — |
| IA-5(2) | Public Key-based Authentication | Perimetro/gestore  | Se si usano autenticatori a chiave pubblica verificare catena, stato, possesso e associazione all’identità. | — |
| IA-5(6) | Protection of Authenticators | Indizio parziale V | Verificare permessi e rotazione di chiavi e segreti, inclusa sostituzione della chiave già in Git. | — |
| IA-6 | Authentication Feedback | Indizio parziale E| Controllare che login e recupero mascherino gli autenticatori e non restituiscano informazioni rivelatrici. | — |
| IA-7 | Cryptographic Module Authentication | Perimetro/gestore  | Identificare moduli crittografici soggetti a requisiti di autenticazione e ottenere prove del fornitore. | — |
| IA-8 | Identification and Authentication (non-organizational Users) | Indizio parziale G | Provare identità univoca degli spettatori locali e Google e collegamento sicuro degli account. | 126 |
| IA-8(1) | Acceptance of PIV Credentials from Other Agencies | Perimetro/gestore  | Motivare applicabilità delle tessere PIV di altre agenzie per utenti esterni. | — |
| IA-11 | Re-authentication | Da documentare  | Richiedere nuova autenticazione per azioni sensibili e dopo eventi definiti. Verificare anche con SSO. | — |

### Tecnici · IR

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| IR-4(1) | Automated Incident Handling Processes | Da documentare  | Automatizzare acquisizione delle evidenze e apertura dei casi con approvazioni per azioni invasive. | — |
| IR-6(1) | Automated Reporting | Da documentare  | Inviare automaticamente segnalazioni ai referenti autorizzati e verificare ricezione. | — |
| IR-7(1) | Automation Support for Availability of Information and Support | Da documentare  | Rendere disponibili in automatico istruzioni e contatti di assistenza anche durante un disservizio. | — |

### Tecnici · RA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| RA-5(2) | Update Vulnerabilities to Be Scanned | Da documentare  | Aggiornare automaticamente le fonti di vulnerabilità e registrare versione e data. | — |

### Tecnici · SC

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SC-2 | Separation of System and User Functionality | Indizio parziale D | Separare interfacce operative e amministrative. Verificare accesso a /keycloak-admin/ dalla rete utenti. | — |
| SC-4 | Information in Shared System Resources | Da documentare  | Provare che cache, file temporanei, sessioni e risorse riutilizzate non espongano dati tra utenti. | — |
| SC-5 | Denial-of-service Protection | Indizio parziale N | Verificare limiti anche su risorse costose, capacità e comportamento sotto carico controllato. | 122 |
| SC-7 | Boundary Protection | Indizio parziale D | Verificare confini interni ed esterni e raggiungibilità effettiva dei servizi amministrativi. | 82 |
| SC-7(3) | Access Points | Indizio parziale D | Ridurre i punti di ingresso e documentare eccezioni locali e percorsi alternativi. | — |
| SC-7(5) | Deny by Default — Allow by Exception | Indizio parziale D | Imporre traffico negato per default anche in uscita e provare la matrice dei flussi autorizzati. | — |
| SC-7(7) | Split Tunneling for Remote Devices | Perimetro/gestore  | Gestore VPN. Verificare blocco dello split tunneling o eccezioni autorizzate. | — |
| SC-7(8) | Route Traffic to Authenticated Proxy Servers | Perimetro/gestore  | Per i flussi selezionati verificare transito tramite proxy autenticato. Nginx in ingresso da solo non lo prova. | — |
| SC-8 | Transmission Confidentiality and Integrity | Indizio parziale L | Completare matrice dei canali con LDAP, Vault, Keycloak, DB SSO e console. Verificare assenza di fallback in chiaro. | 29, 61, 62, 114, 120, 174, 194 |
| SC-8(1) | Cryptographic Protection | Indizio parziale L | Verificare certificati e rifiuto di CA o nomi errati su ogni tratta protetta. | — |
| SC-10 | Network Disconnect | Indizio parziale E| Distinguere timeout delle connessioni da timeout SSO e provare disconnessione a fine sessione e inattività. | — |
| SC-15 | Collaborative Computing Devices and Applications | Perimetro/gestore  | Identificare strumenti collaborativi gestiti e verificare blocco di attivazione remota e indicatori di uso. | — |
| SC-20 | Secure Name/address Resolution Service (authoritative Source) | Perimetro/gestore  | Gestore DNS autoritativo. Richiedere evidenza di autenticità e integrità delle risposte. | — |
| SC-21 | Secure Name/address Resolution Service (recursive or Caching Resolver) | Perimetro/gestore  | Gestore resolver. Verificare validazione delle risposte DNS e gestione degli errori. | — |
| SC-22 | Architecture and Provisioning for Name/address Resolution Service | Perimetro/gestore  | Gestore DNS. Documentare separazione dei ruoli e ridondanza dei server. | — |
| SC-23 | Session Authenticity | Indizio parziale S | Provare cambio ID al login, CSRF, invalidazione locale e SSO e comportamento dei token al logout. | 123, 177 |
| SC-28 | Protection of Information at Rest | Da documentare  | Verificare protezione dei dati attivi di DB, LDAP, log e snapshot su disco oltre alle copie. | 39, 50, 161, 162, 163, 164, 165, 166 |
| SC-28(1) | Cryptographic Protection | Da documentare  | Acquisire prova di cifratura dei volumi e separazione delle chiavi. Estenderla ai dati non protetti. | — |
| SC-39 | Process Isolation | Indizio parziale D | Verificare isolamento dei processi, namespace e privilegi dei servizi e dell’host. | — |

### Tecnici · SI

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SI-2(2) | Automated Flaw Remediation Status | Da documentare  | Generare automaticamente stato patch di host, immagini e dipendenze rispetto alle versioni approvate. | — |
| SI-3 | Malicious Code Protection | Perimetro/gestore  | Gestore host. Verificare protezione antimalware, aggiornamenti, controllo dei contenuti e gestione degli allarmi. | 176 |
| SI-4(2) | Automated Tools and Mechanisms for Real-time Analysis | Da documentare  | Analizzare eventi in tempo reale con regole per anomalie di autenticazione e vendite. | — |
| SI-4(4) | Inbound and Outbound Communications Traffic | Da documentare  | Monitorare comunicazioni in entrata e uscita e rilevare destinazioni o volumi anomali. | — |
| SI-4(5) | System-generated Alerts | Da documentare  | Configurare notifiche su eventi critici e verificare consegna e presa in carico. | — |
| SI-7 | Software, Firmware, and Information Integrity | Indizio parziale D | Verificare integrità di immagini, JAR, configurazioni e file critici e allertare sulle modifiche. | 2, 64, 65, 66, 67, 68, 69, 133 |
| SI-7(1) | Integrity Checks | Da documentare  | Eseguire controlli di integrità a rilascio, avvio e intervalli definiti con esiti registrati. | — |
| SI-8 | Spam Protection | Perimetro/gestore  | Verificare se esiste servizio di posta in perimetro e richiedere evidenza dei filtri antispam. | — |
| SI-8(2) | Automatic Updates | Perimetro/gestore  | Per la posta inclusa verificare aggiornamento automatico delle regole antispam. | — |
| SI-10 | Information Input Validation | Indizio parziale H | Estendere validazione server a tutti gli ingressi. Testare valori limite, duplicati e disponibilità concorrente. | 189, 191, 195 |
| SI-11 | Error Handling | Lacuna osservata ! | Sostituire e.getMessage() nel redirect con codice generico e ID evento. Conservare dettagli solo nei log protetti. | — |
| SI-16 | Memory Protection | Perimetro/gestore  | Gestore host. Verificare mitigazioni di esecuzione in memoria e protezioni dei processi nei runtime impiegati. | — |

## Misti


### Misti · AC

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AC-2 | Account Management | Indizio parziale K | Definire chi approva, crea, riesamina e revoca gli account. Registrare un ciclo completo. | — |
| AC-2(13) | Disable Accounts for High-risk Individuals | Da documentare  | Fissare tempi e canale urgente per bloccare utenti ad alto rischio e revocarne le sessioni. | — |
| AC-6 | Least Privilege | Indizio parziale K | Scope limitato e account tecnico verificato. Completare riesame dei privilegi DB e prove applicative per profilo. | 27, 57, 76, 77, 78, 79, 80, 81 |
| AC-6(2) | Non-privileged Access for Nonsecurity Functions | Da documentare  | Usare account ordinari per attività quotidiane e tracciare il passaggio a ruoli privilegiati. | — |
| AC-6(5) | Privileged Accounts | Da documentare  | Censire gli amministratori autorizzati di host, DB, Vault e realm. Eliminare privilegi permanenti superflui. | — |
| AC-17 | Remote Access | Perimetro/gestore  | Definire se il personale entra da remoto, autorizzare metodi e registrare accessi. | — |
| AC-17(4) | Privileged Commands and Access | Perimetro/gestore  | Autorizzare e registrare comandi privilegiati remoti solo per esigenze documentate. | — |
| AC-20(1) | Limits on Authorized Use | Perimetro/gestore  | Verificare requisiti dei sistemi esterni o accordi validi prima di consentirne l’uso. | — |
| AC-20(2) | Portable Storage Devices — Restricted Use | Perimetro/gestore  | Limitare supporti aziendali su sistemi esterni e verificare le restrizioni. | — |

### Misti · AU

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AU-2 | Event Logging | Indizio parziale K | Concordare catalogo eventi per login, acquisti, dinieghi e modifiche. Riesaminarlo con i responsabili. | — |
| AU-4 | Audit Log Storage Capacity | Indizio parziale D | Dimensionare spazio e rotazione in base ai volumi e alla conservazione approvata. Simulare saturazione. | — |
| AU-6 | Audit Record Review, Analysis, and Reporting | Da documentare  | Assegnare revisori e frequenza. Produrre rapporti sulle anomalie e tracciare le azioni. | — |
| AU-11 | Audit Record Retention | Indizio parziale K | Motivare durata per ogni fonte, verificare recuperabilità e cancellazione allo scadere. | — |

### Misti · CA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CA-7 | Continuous Monitoring | Da documentare  | Stabilire indicatori, frequenze, soglie e rapporti periodici sullo stato dei controlli. | — |

### Misti · CM

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CM-2 | Baseline Configuration | Indizio parziale D | Versionare anche stato atteso del realm, Vault e host senza segreti. Approvare la versione di riferimento. | — |
| CM-2(3) | Retention of Previous Configurations | Indizio parziale J | Conservare versioni ripristinabili e dimostrare il ritorno alla precedente senza riutilizzare chiavi esposte. | — |
| CM-2(7) | Configure Systems and Components for High-risk Areas | Perimetro/gestore  | Per trasferte ad alto rischio predisporre profili dedicati e bonifica al rientro. | — |
| CM-3(2) | Testing, Validation, and Documentation of Changes | Indizio parziale H | Collegare ogni modifica a test, esiti e criteri di ripristino prima del rilascio. | — |
| CM-4(2) | Verification of Controls | Da documentare  | Ripetere le verifiche di sicurezza dopo i cambi e confrontare esiti con la versione precedente. | — |
| CM-5 | Access Restrictions for Change | Da documentare  | Verificare protezioni del ramo, approvazioni e permessi di distribuzione e accesso fisico. | — |
| CM-6 | Configuration Settings | Indizio parziale D | Formalizzare parametri sicuri per componente, eccezioni e controlli delle deviazioni. | 28, 93, 94, 95, 96, 97, 98 |
| CM-7(5) | Authorized Software | Da documentare  | Definire software autorizzato, imporre blocco predefinito delle alternative e riesaminare l’elenco. | — |
| CM-8 | System Component Inventory | Indizio parziale D | Integrare inventario con host, versioni, dipendenze, responsabili e identificatori univoci. | 153, 154 |
| CM-11 | User-installed Software | Perimetro/gestore  | Stabilire chi può installare software sulle postazioni e verificarne l’applicazione. | — |

### Misti · CP

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CP-6 | Alternate Storage Site | Da documentare  | Individuare deposito alternativo delle copie con accordi, accessi e protezioni equivalenti. | — |
| CP-8(2) | Single Points of Failure | Da documentare  | Individuare punti singoli di guasto delle linee e provare percorsi indipendenti. | — |
| CP-9 | System Backup | Indizio parziale B | Pianificare copie di dati, configurazioni e documentazione, includendo Vault in modo consistente. | 124 |
| CP-10 | System Recovery and Reconstitution | Da documentare  | Scrivere ed eseguire il ripristino ordinato di Vault, DB, LDAP, realm e applicazione. Misurare tempi. | — |

### Misti · IA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| IA-4 | Identifier Management | Da documentare  | Approvare emissione, unicità, revoca e intervallo prima del riuso degli identificatori. | — |
| IA-4(4) | Identify User Status | Da documentare  | Distinguere dipendenti, collaboratori e terzi negli identificatori o attributi e verificarli. | — |
| IA-5 | Authenticator Management | Indizio parziale V | Coprire consegna, protezione, sostituzione per compromissione e revoca anche per utenti e certificati. | 121, 155 |
| IA-8(2) | Acceptance of External Authenticators | Indizio parziale G | Approvare fornitori di autenticatori esterni e verificarne requisiti e livelli di garanzia. | — |
| IA-8(4) | Use of Defined Profiles | Indizio parziale G | Selezionare profilo di federazione e documentare verifica di emittente, destinatario e parametri OIDC. | — |
| IA-12(5) | Address Confirmation | Da documentare  | Confermare un recapito tramite canale separato e conservare prova dell’avvenuta conferma. | — |

### Misti · MA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| MA-3(2) | Inspect Media | Da documentare  | Controllare i supporti diagnostici per codice malevolo prima dell’uso e conservare l’esito. | — |
| MA-4 | Nonlocal Maintenance | Perimetro/gestore  | Autorizzare e tracciare manutenzione remota con autenticazione forte e chiusura verificata. | — |

### Misti · MP

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| MP-4 | Media Storage | Da documentare  | Proteggere archivi fisici e digitali e mantenere inventario e accessi. | — |
| MP-6 | Media Sanitization | Da documentare  | Bonificare dischi e supporti prima di riuso o dismissione e produrre attestazione. | — |
| MP-7 | Media Use | Da documentare  | Limitare supporti rimovibili, vietare quelli senza proprietario e verificare le restrizioni. | — |

### Misti · PS

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| PS-4 | Personnel Termination | Da documentare  | Alla cessazione revocare sessioni, account e chiavi e registrare restituzione dei beni. | — |
| PS-5 | Personnel Transfer | Da documentare  | Al cambio di ruolo rimuovere privilegi precedenti e verificare quelli nuovi. | — |

### Misti · RA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| RA-5 | Vulnerability Monitoring and Scanning | Da documentare  | Programmare scansioni autorizzate di dipendenze, immagini e host, definire tempi di correzione e ripetere verifiche. | — |
| RA-5(5) | Privileged Access | Da documentare  | Definire privilegi minimi e autorizzazioni per verifiche autenticate dei componenti selezionati. | — |

### Misti · SA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SA-10 | Developer Configuration Management | Indizio parziale J | Proteggere modifiche a sorgenti e build, tracciare difetti e autorizzazioni di rilascio. | 83, 84, 85, 86, 87, 88, 178, 179, 180, 181, 182, 183 |
| SA-11 | Developer Testing and Evaluation | Indizio parziale H | Introdurre piano di test ripetibile, integrazione in pipeline e registro di correzione e riprova. | — |
| SA-22 | Unsupported System Components | Indizio parziale D | Verificare ciclo di supporto delle versioni e pianificare sostituzione o supporto alternativo. | — |

### Misti · SC

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SC-7(4) | External Telecommunications Services | Perimetro/gestore  | Per ogni linea esterna definire interfacce gestite, filtri e revisione delle eccezioni. | — |
| SC-12 | Cryptographic Key Establishment and Management | Indizio parziale V | Inventariare chiavi e custodi, definire rinnovo, revoca, distruzione e recupero e provarli. | 190 |
| SC-13 | Cryptographic Protection | Indizio parziale L | Definire algoritmi e moduli ammessi per ogni uso e raccogliere evidenze di configurazione e validazione. | — |
| SC-17 | Public Key Infrastructure Certificates | Indizio parziale V | Verificare gestione della CA di laboratorio, fiducia, emissione e revoca prima di un rilascio. | 60 |
| SC-18 | Mobile Code | Da documentare  | Definire codice mobile ammesso. Inventariare script e valutare CSP senza unsafe-inline con test del login. | 38 |

### Misti · SI

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SI-2 | Flaw Remediation | Da documentare  | Stabilire processo patch con tempi per gravità, test di compatibilità e verifica del rilascio. | 16, 32, 47, 99, 100, 101, 134, 159, 160, 193 |
| SI-4 | System Monitoring | Da documentare  | Definire obiettivi e fonti di monitoraggio e verificare rilevamento e risposta. La sola raccolta log è insufficiente. | — |
| SI-7(7) | Integration of Detection and Response | Da documentare  | Collegare allarmi di integrità a procedure di incidente e provare l’escalation. | — |
| SI-12 | Information Management and Retention | Da documentare  | Stabilire tempi per utenti, ordini, log e copie. Automatizzare cancellazione e provare eccezioni di conservazione. | — |

### Misti · SR

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SR-10 | Inspection of Systems or Components | Da documentare  | Ispezionare componenti alla consegna e dopo eventi sospetti e registrare le verifiche. | — |
| SR-11 | Component Authenticity | Da documentare  | Verificare provenienza e autenticità rispetto a fonti fidate e segnalare componenti contraffatti. | — |

## Organizzativi


### Organizzativi · AC

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AC-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per accessi. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| AC-2(5) | Inactivity Logout | Da documentare  | Istruire il personale sul logout per assenze prolungate e documentare la presa visione. | — |
| AC-5 | Separation of Duties | Da documentare  | Separare chi vende, chi modifica autorizzazioni e chi controlla i log. Approvare una matrice delle incompatibilità. | — |
| AC-6(7) | Review of User Privileges | Da documentare  | Riesaminare periodicamente le assegnazioni e conservare verbali e revoche. | — |
| AC-14 | Permitted Actions Without Identification or Authentication | Indizio parziale S | Inventariare funzioni anonime e giustificare ogni percorso pubblico nel piano di sicurezza. | — |
| AC-18 | Wireless Access | Perimetro/gestore  | Gestore rete. Approvare reti wireless e configurazioni consentite. | — |
| AC-19 | Access Control for Mobile Devices | Perimetro/gestore  | Stabilire requisiti e autorizzazioni per i dispositivi mobili del personale. | — |
| AC-20 | Use of External Systems | Perimetro/gestore  | Regolare uso di dispositivi e sistemi esterni da parte del personale. | — |
| AC-21 | Information Sharing | Da documentare  | Definire chi può condividere dati di spettatori e ordini e con quali destinatari. | 140 |
| AC-22 | Publicly Accessible Content | Da documentare  | Nominare chi pubblica eventi, formarlo e registrare controlli e rimozione di dati riservati. | 167 |

### Organizzativi · AT

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AT-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per formazione. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| AT-2 | Literacy Training and Awareness | Da documentare  | Formare personale e nuovi incaricati sui rischi e registrare presenze e aggiornamenti. | — |
| AT-2(2) | Insider Threat | Da documentare  | Insegnare a riconoscere e segnalare comportamenti interni anomali con esempi di botteghino. | — |
| AT-2(3) | Social Engineering and Mining | Da documentare  | Esercitare il riconoscimento di phishing, impersonificazione e raccolta indebita di dati. | — |
| AT-3 | Role-based Training | Da documentare  | Preparare moduli distinti per sviluppatori, operatori e amministratori prima dell’abilitazione. | — |
| AT-4 | Training Records | Da documentare  | Conservare registro corsi con persona, data, esito e durata di conservazione. | — |

### Organizzativi · AU

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| AU-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per audit. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |

### Organizzativi · CA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CA-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per valutazione e monitoraggio. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| CA-2 | Control Assessments | Indizio parziale R | Approvare piano, perimetro e metodi di verifica e produrre risultati per obiettivo 53A. | — |
| CA-2(1) | Independent Assessors | Da documentare  | Designare valutatore indipendente e documentarne autonomia e competenze. | — |
| CA-3 | Information Exchange | Indizio parziale G | Formalizzare lo scambio con Google e altri servizi con dati, protezioni, referenti e riesame. | — |
| CA-5 | Plan of Action and Milestones | Indizio parziale R | Assegnare a ogni lacuna proprietario, scadenza e criteri di chiusura e aggiornare il piano. | — |
| CA-6 | Authorization | Da documentare  | Identificare chi autorizza sistema e controlli comuni e raccogliere decisione sul rischio residuo. | — |
| CA-7(1) | Independent Assessment | Da documentare  | Prevedere verifiche periodiche indipendenti e conservarne i rapporti. | — |
| CA-7(4) | Risk Monitoring | Da documentare  | Riesaminare variazioni di rischio, efficacia delle misure e aderenza alle decisioni. | — |
| CA-9 | Internal System Connections | Indizio parziale D | Approvare e riesaminare connessioni interne con dati, porte, scopi e responsabili. | — |

### Organizzativi · CM

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CM-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per configurazione. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| CM-3 | Configuration Change Control | Indizio parziale J | Definire richiesta, approvazione, tracciamento e riesame delle modifiche con registro. | — |
| CM-3(4) | Security and Privacy Representatives | Da documentare  | Coinvolgere responsabili sicurezza e privacy nelle decisioni di modifica e verbalizzare. | — |
| CM-4 | Impact Analyses | Da documentare  | Documentare impatto su dati, accessi e disponibilità prima di modificare una configurazione. | — |
| CM-7(1) | Periodic Review | Da documentare  | Pianificare revisione periodica di porte, protocolli e funzioni con verbale delle rimozioni. | — |
| CM-9 | Configuration Management Plan | Da documentare  | Redigere piano con ruoli, elementi sotto controllo, ciclo di modifica e accessi. | 70, 71, 72, 73, 74, 75 |
| CM-10 | Software Usage Restrictions | Da documentare  | Censire licenze e vincoli di utilizzo e controllare software e condivisioni. | — |
| CM-12 | Information Location | Indizio parziale F | Mappare dati e copie su DB, LDAP, log e backup indicando accessi e variazioni. | — |

### Organizzativi · CP

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| CP-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per continuità. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| CP-2 | Contingency Plan | Da documentare  | Definire priorità, tempi di ripresa e perdita dati tollerabile per vendite e convalida biglietti. | — |
| CP-2(1) | Coordinate with Related Plans | Da documentare  | Allineare continuità con incidenti, emergenze e piani dei fornitori. | — |
| CP-2(3) | Resume Mission and Business Functions | Da documentare  | Descrivere modalità degradata del botteghino e tempi per riprendere le vendite. | — |
| CP-2(8) | Identify Critical Assets | Indizio parziale F | Elencare asset critici e dipendenze per ripartenza, comprese chiavi e identità. | — |
| CP-3 | Contingency Training | Da documentare  | Formare gli incaricati al recupero e registrare prove per ruolo. | — |
| CP-4 | Contingency Plan Testing | Da documentare  | Eseguire esercitazione di indisponibilità e documentare tempi, esiti e correzioni. | — |
| CP-4(1) | Coordinate with Related Plans | Da documentare  | Coordinare la prova con referenti di incidenti, infrastruttura e servizi esterni. | — |
| CP-6(1) | Separation from Primary Site | Da documentare  | Motivare la separazione rispetto ai rischi comuni di guasto o disastro. | — |
| CP-6(3) | Accessibility | Da documentare  | Valutare accessibilità delle copie durante emergenze e predisporre modalità alternative. | — |
| CP-7 | Alternate Processing Site | Da documentare  | Predisporre ambiente alternativo con risorse, accordi e tempi di attivazione. | — |
| CP-7(1) | Separation from Primary Site | Da documentare  | Dimostrare indipendenza del sito di ripresa rispetto ai rischi del primario. | — |
| CP-7(2) | Accessibility | Da documentare  | Verificare raggiungibilità del sito alternativo in condizioni degradate. | — |
| CP-7(3) | Priority of Service | Da documentare  | Concordare priorità del servizio di ripresa con il fornitore e conservare SLA. | — |
| CP-8 | Telecommunications Services | Da documentare  | Prevedere connettività alternativa e tempi di attivazione per funzioni essenziali. | — |
| CP-8(1) | Priority of Service Provisions | Da documentare  | Concordare priorità di ripristino delle linee e verificare clausole applicabili. | — |

### Organizzativi · IA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| IA-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per identità. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| IA-12 | Identity Proofing | Da documentare  | Stabilire il livello di verifica dell’identità per ruolo prima di rilasciare credenziali. | — |
| IA-12(2) | Identity Evidence | Da documentare  | Definire evidenze di identità accettabili per ruolo e minimizzare i dati raccolti. | — |
| IA-12(3) | Identity Evidence Validation and Verification | Da documentare  | Descrivere come validare le evidenze e associarle alla persona con esito tracciato. | — |

### Organizzativi · IR

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| IR-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per incidenti. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| IR-2 | Incident Response Training | Da documentare  | Addestrare il personale a riconoscere e gestire incidenti e documentare richiami periodici. | — |
| IR-3 | Incident Response Testing | Da documentare  | Simulare compromissione di credenziali e registrare tempi, criticità e miglioramenti. | — |
| IR-3(2) | Coordination with Related Plans | Da documentare  | Coordinare simulazione con continuità, recupero e referenti esterni. | — |
| IR-4 | Incident Handling | Da documentare  | Scrivere procedure per analisi, contenimento, eliminazione, recupero e lezioni apprese. | — |
| IR-5 | Incident Monitoring | Da documentare  | Tenere registro incidenti con classificazione, assegnatario, cronologia ed esito. | — |
| IR-6 | Incident Reporting | Da documentare  | Definire destinatari, canali e tempi di segnalazione e provare un avviso. | — |
| IR-6(3) | Supply Chain Coordination | Da documentare  | Concordare escalation degli incidenti con fornitori e manutentori delle dipendenze. | — |
| IR-7 | Incident Response Assistance | Da documentare  | Predisporre referente e canale di assistenza per operatori e utenti. | — |
| IR-8 | Incident Response Plan | Da documentare  | Approvare piano incidenti con ruoli, metriche, distribuzione protetta e aggiornamenti. | — |

### Organizzativi · MA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| MA-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per manutenzione. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| MA-2 | Controlled Maintenance | Da documentare  | Pianificare, autorizzare e registrare manutenzioni e controllare il sistema al termine. | — |
| MA-3 | Maintenance Tools | Da documentare  | Inventariare gli strumenti di manutenzione e approvarne l’utilizzo. | — |
| MA-3(1) | Inspect Tools | Da documentare  | Ispezionare strumenti prima dell’uso e registrare alterazioni o anomalie. | — |
| MA-3(3) | Prevent Unauthorized Removal | Da documentare  | Impedire uscita non autorizzata di strumenti contenenti dati o bonificarli. | — |
| MA-5 | Maintenance Personnel | Da documentare  | Tenere elenco tecnici autorizzati e supervisione prevista per esterni. | — |
| MA-6 | Timely Maintenance | Da documentare  | Definire tempi di intervento e disponibilità di ricambi per componenti critici. | — |

### Organizzativi · MP

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| MP-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per supporti. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| MP-2 | Media Access | Da documentare  | Limitare accesso a supporti e copie a personale nominato e registrarne la consegna. | — |
| MP-3 | Media Marking | Da documentare  | Stabilire marcature per supporti sensibili ed eccezioni ammesse. | — |
| MP-5 | Media Transport | Da documentare  | Documentare protezione e catena di custodia nel trasporto delle copie. | — |

### Organizzativi · PE

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| PE-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per sedi e infrastrutture fisiche. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| PE-2 | Physical Access Authorizations | Perimetro/gestore  | Gestore sede. Approvare elenco accessi fisici, rivederlo e revocare autorizzazioni scadute. | — |
| PE-3 | Physical Access Control | Perimetro/gestore  | Gestore sede. Verificare identità agli ingressi e registrare accessi, accompagnamento e chiavi. | — |
| PE-4 | Access Control for Transmission | Perimetro/gestore  | Gestore sede. Proteggere cablaggi e armadi e acquisire verifica delle aree attraversate. | — |
| PE-5 | Access Control for Output Devices | Perimetro/gestore  | Gestore sede. Limitare accesso a stampanti e biglietti emessi e verificare ritiro. | — |
| PE-6 | Monitoring Physical Access | Perimetro/gestore  | Gestore sede. Riesaminare registri di ingresso e coordinare anomalie con risposta incidenti. | — |
| PE-6(1) | Intrusion Alarms and Surveillance Equipment | Perimetro/gestore  | Gestore sede. Documentare copertura e test di allarmi e sorveglianza. | — |
| PE-8 | Visitor Access Records | Perimetro/gestore  | Gestore sede. Conservare e riesaminare registro visitatori con accesso limitato. | — |
| PE-9 | Power Equipment and Cabling | Perimetro/gestore  | Gestore sede. Richiedere rapporto su alimentazione e protezione dei cavi. | — |
| PE-10 | Emergency Shutoff | Perimetro/gestore  | Gestore sede. Identificare e proteggere arresto elettrico di emergenza e provarlo. | — |
| PE-11 | Emergency Power | Perimetro/gestore  | Gestore sede. Verificare autonomia UPS e arresto ordinato o passaggio ad alimentazione alternativa. | — |
| PE-12 | Emergency Lighting | Perimetro/gestore  | Gestore sede. Verificare illuminazione di emergenza e rapporti di prova. | — |
| PE-13 | Fire Protection | Perimetro/gestore  | Gestore sede. Richiedere evidenze di rilevamento, estinzione e manutenzione antincendio. | — |
| PE-13(1) | Detection Systems – Automatic Activation and Notification | Perimetro/gestore  | Gestore sede. Verificare attivazione automatica e notifica degli allarmi incendio. | — |
| PE-14 | Environmental Controls | Perimetro/gestore  | Gestore sede. Definire soglie ambientali e ottenere registri di temperatura e umidità. | — |
| PE-15 | Water Damage Protection | Perimetro/gestore  | Gestore sede. Verificare intercettazione acqua e accessibilità delle valvole. | — |
| PE-16 | Delivery and Removal | Perimetro/gestore  | Gestore sede. Autorizzare e registrare ingresso e uscita di apparecchiature. | — |
| PE-17 | Alternate Work Site | Perimetro/gestore  | Valutare protezioni e comunicazioni di sicurezza per lavoro da sedi alternative. | — |

### Organizzativi · PL

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| PL-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per pianificazione. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| PL-2 | System Security and Privacy Plans | Indizio parziale F | Redigere piano di sicurezza e privacy con confini, responsabilità, dipendenze e stato delle misure. | — |
| PL-4 | Rules of Behavior | Da documentare  | Far accettare regole d’uso agli utenti autorizzati e rinnovarle a ogni modifica. | — |
| PL-4(1) | Social Media and External Site/application Usage Restrictions | Da documentare  | Regolare pubblicazioni social, siti esterni e uso di credenziali aziendali. | — |
| PL-8 | Security and Privacy Architectures | Indizio parziale F | Aggiornare architettura sicurezza e privacy per Google, reti effettive e flussi dei dati. | — |
| PL-10 | Baseline Selection | Indizio parziale F | Approvare la scelta Moderate e distinguere eventuali requisiti privacy separati. | — |
| PL-11 | Baseline Tailoring | Indizio parziale R | Documentare adattamento con esclusioni motivate, misure compensative, parametri e approvazioni. | — |

### Organizzativi · PS

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| PS-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per personale. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| PS-2 | Position Risk Designation | Da documentare  | Assegnare livello di rischio a ogni posizione e riesaminarlo quando cambiano le mansioni. | — |
| PS-3 | Personnel Screening | Da documentare  | Definire verifiche preliminari proporzionate al ruolo e registrare l’esito. | — |
| PS-6 | Access Agreements | Da documentare  | Raccogliere accordi di accesso e riservatezza prima dell’abilitazione e aggiornarli. | 17, 18, 19, 20, 21, 22 |
| PS-7 | External Personnel Security | Da documentare  | Inserire requisiti per personale esterno e obblighi di notifica dei cambiamenti. | — |
| PS-8 | Personnel Sanctions | Da documentare  | Formalizzare processo disciplinare e comunicazioni per violazioni delle regole. | — |
| PS-9 | Position Descriptions | Da documentare  | Includere responsabilità di sicurezza e privacy nelle descrizioni dei ruoli. | — |

### Organizzativi · RA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| RA-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per rischio. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| RA-2 | Security Categorization | Indizio parziale F | Formalizzare motivazione degli impatti e approvazione della categorizzazione. | — |
| RA-3 | Risk Assessment | Indizio parziale R | Integrare minacce con probabilità, impatto, rischio residuo, titolari e riesame. | — |
| RA-3(1) | Supply Chain Risk Assessment | Da documentare  | Valutare rischi di immagini Docker, librerie, identità federata e fornitori. | — |
| RA-5(11) | Public Disclosure Program | Da documentare  | Pubblicare canale e procedura per ricevere e gestire segnalazioni di vulnerabilità. | — |
| RA-7 | Risk Response | Indizio parziale R | Registrare decisione di trattamento, tempi, titolare e accettazione del rischio residuo. | — |
| RA-9 | Criticality Analysis | Indizio parziale F | Ordinare componenti per criticità rispetto a emissione, acquisto e convalida dei biglietti. | — |

### Organizzativi · SA

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SA-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per acquisizione e sviluppo. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| SA-2 | Allocation of Resources | Da documentare  | Allocare budget, persone e tempo per sicurezza e privacy con approvazione. | — |
| SA-3 | System Development Life Cycle | Indizio parziale J | Definire controlli, ruoli e verifiche per progettazione, sviluppo, esercizio e dismissione. | 15, 132 |
| SA-4 | Acquisition Process | Da documentare  | Inserire sicurezza, privacy, documentazione e criteri di accettazione negli acquisti. | — |
| SA-4(1) | Functional Properties of Controls | Da documentare  | Chiedere al fornitore descrizioni verificabili delle funzioni di sicurezza. | — |
| SA-4(2) | Design and Implementation Information for Controls | Da documentare  | Richiedere documentazione di progetto e implementazione con dettaglio adeguato al rischio. | — |
| SA-4(9) | Functions, Ports, Protocols, and Services in Use | Da documentare  | Richiedere elenco di porte, protocolli, funzioni e servizi necessari per prodotto. | — |
| SA-4(10) | Use of Approved PIV Products | Perimetro/gestore  | Documentare se è richiesto acquistare prodotti PIV approvati, altrimenti motivare esclusione. | — |
| SA-5 | System Documentation | Indizio parziale R | Completare manuali sicuri per amministratori e utenti e controllarne la distribuzione. | — |
| SA-8 | Security and Privacy Engineering Principles | Indizio parziale F | Formalizzare principi di progettazione sicura e privacy con esempi e riesami. | — |
| SA-9 | External System Services | Indizio parziale G | Definire requisiti per Google e altri servizi, responsabilità e monitoraggio del fornitore. | — |
| SA-9(2) | Identification of Functions, Ports, Protocols, and Services | Indizio parziale G | Documentare servizi esterni necessari con funzioni, porte e protocolli dichiarati. | — |
| SA-15 | Development Process, Standards, and Tools | Da documentare  | Approvare strumenti, versioni, standard di sviluppo e criteri di revisione periodica. | — |
| SA-15(3) | Criticality Analysis | Da documentare  | Richiedere analisi di criticità dei moduli durante sviluppo e a ogni variazione rilevante. | — |

### Organizzativi · SC

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SC-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per protezione delle comunicazioni e dei sistemi. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |

### Organizzativi · SI

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SI-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per integrità. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| SI-5 | Security Alerts, Advisories, and Directives | Da documentare  | Iscrivere referenti agli avvisi dei fornitori e tracciare impatto, distribuzione e risposta. | — |

### Organizzativi · SR

| ID | Controllo | Stato e fonte | Attività e prova da raccogliere | IR |
|---|---|---|---|---|
| SR-1 | Policy and Procedures | Da documentare  | Approvare e distribuire politica e procedure per filiera. Nominare responsabile, frequenza ed eventi di revisione. Conservare versioni e destinatari. | — |
| SR-2 | Supply Chain Risk Management Plan | Da documentare  | Redigere piano rischi fornitori con fasi, responsabili, riesami e accesso protetto. | — |
| SR-2(1) | Establish SCRM Team | Da documentare  | Designare gruppo responsabile della filiera e definire competenze e contatti. | — |
| SR-3 | Supply Chain Controls and Processes | Da documentare  | Definire misure per provenienza, consegna, manutenzione e dismissione e registrare deroghe. | — |
| SR-5 | Acquisition Strategies, Tools, and Methods | Da documentare  | Stabilire canali di approvvigionamento fidati e criteri di scelta di prodotti e librerie. | — |
| SR-6 | Supplier Assessments and Reviews | Da documentare  | Riesaminare periodicamente fornitori, dipendenze critiche e cambi di proprietà o supporto. | — |
| SR-8 | Notification Agreements | Da documentare  | Concordare tempi e canali di notifica di compromissioni o variazioni della filiera. | — |
| SR-11(1) | Anti-counterfeit Training | Da documentare  | Formare acquisti e tecnici a riconoscere e segnalare componenti contraffatti. | — |
| SR-11(2) | Configuration Control for Component Service and Repair | Da documentare  | Tracciare componenti prima e dopo interventi di riparazione e autorizzare sostituzioni. | — |
| SR-12 | Component Disposal | Da documentare  | Documentare dismissione sicura di componenti, dati e documentazione con verbale. | — |

---

## Registro incrementale per la tesina

### 21 dicembre 2026 · Ricostruzione delle tappe iniziali

La matrice precedente fotografa il primo ciclo AC. Per conoscere gli sviluppi successivi si leggono le voci datate in fondo al documento. Le rettifiche indicano quale conclusione precedente aggiornano, mantenendo visibili le motivazioni originali.

- [Valutazione iniziale ricostruita](12a_baseline_iniziale_ricostruita.md) · Rigenerata dai dati e dallo script della prima analisi. Conserva la prima proposta di lavoro e le lacune osservate allora. Non è una copia recuperata da Git.
- [Stato al primo ciclo AC](12b_stato_primo_ciclo_AC.md) · Copia integrale del registro prima di questa appendice, incluse prove e limitazioni.
- [Confronto con IriusRisk](10_riscontro_nist.md) e [guida iniziale](11_guida_implementazione.md) · Le proposte della guida vanno confrontate con le prove datate prima di essere considerate realizzate.

#### Come è cambiata la valutazione

| Tappa | Tecnici con riscontro su 89 | Tecnici e misti su 146 | Motivo della variazione |
|---|---:|---:|---|
| Prima analisi | 26 | 46 | Censimento iniziale |
| Prove di recupero | 27 | 47 | CP-9(1), ripristino isolato dei due database |
| Automazione account | 28 | 48 | AC-2(1), verifica del flusso di registrazione e delle credenziali tecniche |
| Riesame dei controlli esistenti | 33 | 53 | AC-6(1), IA-5(1), IA-6, SC-10 e CP-10(2) erano già supportati da evidenze |
| Primo ciclo di sviluppo AC | 33 | 53 | Nuove verifiche su voci già censite. Nessun doppio conteggio |

I passaggi intermedi sono ricostruiti dalle variazioni documentate. I conteggi misurano la presenza di evidenze, anche parziali. La crescita da 26 a 33 non equivale a sette nuovi controlli completati.

#### Decisioni e lezioni apprese

- **Priorità.** La prima proposta raggruppava gli interventi per rischio. Per preparare l’esame si è scelto di procedere per famiglia, prima con le voci tecniche, poi con le miste e infine con le organizzative.
- **Keycloak.** La prima analisi segnalava Full Scope Allowed attivo. Un aggiornamento parziale del client ha cancellato le regole UMA. Il solo ripristino dello scope non è bastato. Dopo il recupero delle regole, il controllo dell’inventario e della Protection API è stato incluso nella verifica. Ogni futura modifica a Keycloak richiede conferma preventiva.
- **Backup.** La possibilità di decifrare una copia non dimostra che tutte le regole siano presenti. Il confronto tra i due backup ha reso necessario verificare anche il contenuto applicativo.
- **Perimetro.** Il biglietto contiene un UUID visualizzato come testo. Generazione grafica e scansione QR restano sviluppi futuri. La postazione Windows e la migrazione di Vault a Raft sono ipotesi progettuali.

#### Criterio per le prossime registrazioni

Aggiungere in fondo una voce datata per ciascun intervento. Riportare ID NIST e riferimento IriusRisk se presente, situazione iniziale, rischio, decisione motivata, modifica, file coinvolti, ambiente di prova, risultato atteso e osservato, evidenza, limiti e lavoro residuo. Distinguere il codice locale dal rilascio effettivo. Se cambia la valutazione, indicare il passaggio dal vecchio al nuovo stato e il motivo. Conservare anche i test falliti e i recuperi, senza credenziali o dati personali.

### 21 dicembre 2026 · AC-2(1), AC-2(3), AC-2(4) · Prova di disabilitazione e riattivazione

**Obiettivo.** Verificare che un amministratore possa sospendere e riabilitare una singola identità, che il monitor ne rilevi lo stato senza privilegi di scrittura e che Keycloak registri le operazioni. Nessun riferimento IriusRisk diretto per queste tre estensioni nella [matrice 09](09_baseline_moderate.csv). Evidenze aggiuntive per AC-6, AU-3, AU-6, AU-7 e AU-12.

#### Architettura e criterio di decisione

Il [monitor](../account-monitor/monitor.py) gira in un [progetto Compose separato](../account-monitor/compose.yaml). Il client tecnico account-monitor usa Client Credentials con view-users e view-events di realm-management, Full Scope Allowed disattivato. La raccolta giornaliera osserva i LOGIN riusciti del client biglietteria e conserva localmente l’ultimo accesso noto. Al primo avvio reale 3 utenti risultavano attivi e 10 avevano storico insufficiente. Gli eventi conservati per 7 giorni non permettevano di ricostruire i 90 giorni precedenti.

La [procedura di riesame](../account-monitor/DISABILITAZIONE.md) separa il rilevamento dalla decisione amministrativa. Il monitor non può disabilitare gli utenti. I 90 giorni sono una soglia proposta per il laboratorio. Nessuno dei 13 utenti esistenti è stato selezionato per una sospensione.

#### Prova A · Inattività simulata

Nella directory account-monitor, il comando `python3 -B review.py demo` esegue [la simulazione](../account-monitor/review.py) su 121 giorni sintetici e sette identità fittizie. Riscrive soltanto i CSV locali della simulazione in reports/simulazione, esclusi da Git. I dati non vengono importati nel realm. Con `python3 -B -m unittest` sono passati 9 test. Solo il profilo inattivo da 100 giorni con approvazione simulata è stato sospeso. L’utente periodico e quello rientrato dopo la segnalazione sono rimasti attivi.

#### Prova B · Cambio di stato reale nel laboratorio

**Ambiente e metodo.** Keycloak 26.5.4, realm biglietteria, OpenLDAP con WRITABLE e Sync Registrations attivi. Prova iniziata alle 20:21 UTC. Sono stati usati comandi Python temporanei tramite [helper amministrativo](../ops/keycloak_lab.py), API REST Keycloak, lettura LDAP e funzione collect() del monitor. Il test è stato avviato manualmente con autorizzazione, senza attendere la soglia di inattività. Le chiamate sotto sono relative a `/admin/realms/biglietteria`. Per una nuova esecuzione occorrono autorizzazione, un nuovo UID univoco e controlli preventivi di assenza in entrambe le directory.

| Fase | Operazione e risultato atteso | Evidenza osservata |
|---|---|---|
| 1. Preparazione | Contare gli utenti e verificare che lo username casuale non esista in Keycloak né in LDAP. Controllare audit amministrativo e ruolo iniziale. | 13 utenti, nome libero, audit attivo, ruolo predefinito utente_base. |
| 2. Creazione | Inviare POST users con enabled=true, dati fittizi, recapito example.invalid e nessuna password impostata. Ricavare l’UUID dall’header Location della risposta 201. | Creato ac23-cac33b3a63e9. GET users/{id} conferma identità abilitata e collegamento LDAP. Una voce LDAP con lo stesso uid. |
| 3. Controllo preliminare | Verificare credenziali e identità collegate prima della sospensione. | Il primo tentativo si è fermato perché Keycloak riportava il tipo password. Il controllo LDAP filtrato per uid e presenza di userPassword non ha trovato tale attributo. Nessun collegamento Google. Non è stato testato un login. |
| 4. Ripresa | Verificare username, email fittizia ed evento CREATE recente per lo stesso UUID. Acquisire lo stato degli altri utenti e gli ID delle risorse e policy UMA prima dei cambi di stato. | Ripresa sulla stessa identità, senza creare un secondo account. |
| 5. Sospensione | Inviare PUT users/{id} con `{"enabled":false}`. Rileggere lo stesso UUID tramite API amministrativa e, separatamente, tramite collect() nel container monitor. | Keycloak false, monitor false. Collegamento LDAP presente e una voce con lo stesso uid. |
| 6. Riattivazione | Inviare PUT users/{id} con `{"enabled":true}` e ripetere le letture. La riattivazione era prevista anche in caso di errore della lettura del monitor. | Keycloak true, monitor true. Stessa identità, una voce LDAP. Account di prova lasciato abilitato. |
| 7. Audit | Consultare GET admin-events?resourceType=USER e filtrare per resourcePath uguale a users/{id}. Controllare autore, tempo ed errori. | In ordine cronologico CREATE, UPDATE, UPDATE. Tutti con autore e timestamp, senza errore riportato. Le due azioni si distinguono grazie alle letture di stato, non al solo nome UPDATE. |
| 8. Integrità | Confrontare gli stati enabled degli altri utenti e gli insiemi degli ID UMA prima e dopo i due aggiornamenti. | Stati dei 13 utenti preesistenti invariati. Identificativi delle risorse e policy invariati. Nessun account eliminato. |

**Come verificare dalla console.** Nel realm biglietteria aprire Users e cercare l’identità di prova. In Events, sezione Admin events, filtrare per tipo USER e confrontare il percorso della risorsa con l’UUID. Gli eventi possono non essere più disponibili dopo la scadenza dello storico. Questa voce conserva il resoconto, non un export grezzo degli eventi.

#### Variazione della valutazione e limiti

- **AC-2(1)** · Dal riscontro configurativo al monitoraggio operativo in sola lettura. Le due osservazioni sono state forzate eseguendo collect() nel container. Non dimostrano che il ciclo giornaliero abbia acquisito la breve sospensione.
- **AC-2(3)** · Dimostrata la sospensione reversibile in Keycloak. La selezione per inattività è stata simulata separatamente. Restano da verificare blocco effettivo di nuovi login, sessioni già aperte, accesso LDAP diretto, percorsi federati e altri motivi di disabilitazione. La presenza della voce LDAP non prova il blocco nella directory.
- **AC-2(4)** · Il precedente campione senza eventi USER è integrato da tre eventi osservati. Rimangono da provare separatamente altre modifiche e la rimozione autorizzata di un account di test. Non è stata eseguita alcuna cancellazione.
- **Conteggi** · Questa appendice documenta i progressi. La matrice iniziale e le percentuali storiche restano invariate fino al prossimo riepilogo datato.
