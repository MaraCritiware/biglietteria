# Teatro Sicuro · Passaggio tra Linux e Windows · 21 dicembre 2026

**Ripresa su Windows.** Aprire la cartella del repository in Codex e leggere questa pagina e il [registro incrementale](diagrammi_threat_modeling/12_copertura_moderate.md), incluse le rettifiche in fondo. Il testo di settembre più sotto è storico. Il branch per l’esame è `codex/teatro-sicuro-pre-esame`. I dati correnti dei servizi restano sul server Linux. Per analizzare la postazione Windows non serve avviare Docker Compose.

## Obiettivo e metodo

La baseline NIST SP 800-53B Moderate è il riferimento principale. IriusRisk integra l’analisi delle minacce. Le [287 voci](diagrammi_threat_modeling/09_baseline_moderate.csv) includono estensioni. Le evidenze parziali non equivalgono a conformità. Procedere per famiglia dando priorità ai controlli tecnici, poi misti e organizzativi. Aggiungere prove datate senza cancellare quelle precedenti. Prima di modificare sistemi, configurazioni o account chiedere conferma alla proprietaria.

## Stato Linux

- Le autorizzazioni delle risorse protette sono delegate a Keycloak UMA. I controlli locali duplicati sui ruoli descritti nel primo ciclo AC sono stati rimossi. GET /components/lista-spettacoli è pubblico. Restano da verificare dashboard e dinieghi reali per profilo, isolamento dei flussi, audit applicativo, blocco per login falliti e timeout.
- Il client biglietteria ha scope limitato. Conservare le regole UMA e verificarne l’inventario prima e dopo interventi autorizzati. Non eseguire gli script amministrativi per inizializzare un clone.
- [Account Monitor](account-monitor/README.md) opera in sola lettura. La simulazione locale è distinta dalla prova di sospensione manuale in Keycloak. Le evidenze sono nel registro. Resta da verificare l’effettivo blocco LDAP e federato.
- I backup cifrati e le prove di ripristino parziale sono descritti nel registro. Questo repository non contiene il database Keycloak, le directory LDAP, i volumi, le chiavi private operative, i segreti o lo storico reale del monitor. La chiave Nginx rimossa resta nei commit precedenti e va considerata esposta. Non riutilizzarla.

## Lavoro Windows proposto

Usare Windows come postazione simulata del botteghino. Iniziare con una ricognizione in sola lettura di edizione, privilegi, blocco schermo, Defender, aggiornamenti, firewall, audit e cifratura. Valutare AC-6, AC-11, AC-11(1), SI-2, SI-3, CM-6, CM-7, AU-12 e SC-28. Applicabilità di Wi-Fi, accesso remoto e dispositivi mobili da motivare. Documentare separatamente le simulazioni. Non inserire in Git rapporti personali o credenziali.

---

## Archivio storico · settembre 2026

# STATO AVANZAMENTO PROGETTO E TESINA: "TEATRO SICURO"
> **Scopo del documento:** Mantenere lo stato esatto del progetto, i dati della Gap Analysis NIST SP 800-53 v5, e il registro delle attività svolte per riprendere il lavoro immediatamente ad ogni nuova sessione.
> **Ultimo aggiornamento:** 24 Settembre 2026

---

## 1. Quadro Generale e Avanzamento
- **Percentuale di completamento stimata:** ~95%
- **Architettura attiva:** Spring Boot 3 + Keycloak (OIDC/UMA) + PostgreSQL (Credenziali Dinamiche JIT) + Nginx (TLS/Reverse Proxy Hardened) + LDAP + Vault Prod (AppRole M2M + Shamir Unseal su volume persistente).
- **Branch Git di lavoro:** `feature/https-implementation`
- **Baseline di riferimento per la sicurezza:** NIST SP 800-53 v5 (esportata tramite IriusRisk da `src/main/resources/countermeasures_biglietteria-1777801179737_2026-09-24.csv`).

---

## 2. Stato Iniziale AS-IS (IriusRisk - NIST SP 800-53 v5)
Su un totale di **108 controlli NIST**:
- **26 Implemented (24%):** Controlli già conformi (TLS 1.2/1.3 su Nginx, security headers, brute force detection e PBKDF2 su Keycloak, query parametrizzate Hibernate/JPA, session fixation protection su Spring Boot).
- **9 N/A (8%):** Controlli esclusi con motivazione tecnica valida (es. TLS su Spring Boot è N/A perché terminato a monte da Nginx su rete interna Docker isolata).
- **73 Required (68%):** Gaps aperti.
  > **Nota fondamentale per la tesina:** Di questi 73 controlli, ben **54 sono le stesse 9 regole Docker replicate sui 6 container** di `docker-compose.yml`. Sanando la configurazione Docker, si chiude il 74% di tutti i requisiti aperti!

---

## 3. Matrice dei Gap Aperti (Le 28 Contromisure Univoche "Required")

### A. Spring Boot Application Server (3 controlli)
| Rif. IriusRisk | Controllo NIST | Oggetto | Stato Attuale | Azione Richiesta |
| :--- | :--- | :--- | :--- | :--- |
| `C-SPRINGBOOT-APPLICATION-SERVER-CNT-02` | **SI-2** | CSRF Protection | `csrf.disable()` in SecurityConfig | Abilitare `CookieCsrfTokenRepository.withHttpOnlyFalse()` |
| `C-SPRINGBOOT-APPLICATION-SERVER-CNT-06` | **SI-2** | CORS Policy | Non definita esplicitamente | Configurare whitelist origini, metodi e header ammessi |
| `C-SPRINGBOOT-APPLICATION-SERVER-CNT-05` | **SA-3** | Dependency Check | Assente nel build Maven | Aggiungere plugin `dependency-check-maven` in `pom.xml` |

### B. Docker & Container Orchestration (9 controlli x 6 container = 54)
| Rif. IriusRisk | Controllo NIST | Oggetto | Stato Attuale | Azione Richiesta |
| :--- | :--- | :--- | :--- | :--- |
| `C-DOCKER-CONTAINER-CNT-02` | **PS-6** | Least privilege build | Container eseguito da `root` | Creare utente dedicato non-root (`appuser`) in Dockerfile |
| `C-DOCKER-CONTAINER-CNT-03` | **SC-6** | Resource limits (Anti-DoS) | Nessun limite di RAM/CPU | Impostare `deploy.resources.limits` in `docker-compose.yml` |
| `C-DOCKER-CONTAINER-CNT-05` | **SC-28** | Rimozione segreti in chiaro | Password in chiaro nel compose | Spostare credenziali in file `.env` protetto |
| `C-DOCKER-CONTAINER-CNT-01`, `06` | **CM-6**, **SA-10** | Hardening Container Runtime | Flag di sicurezza assenti | Aggiungere `security_opt: [no-new-privileges:true]`, `cap_drop: [ALL]` |
| `C-DOCKER-CONTAINER-CNT-04` | **AC-6** | Mount directory host | Volumi generici | Verificare isolamento volumi host |
| `C-DOCKER-CONTAINER-CNT-09` | **SA-10** | Segmentazione di rete | Porte admin esposte su `0.0.0.0` | Binding solo su `127.0.0.1` per porte 5050, 8090, 8200 |
| `C-DOCKER-CONTAINER-CNT-07`, `08` | **SI-7**, **CM-9** | Integrità immagini | Immagini base generiche | Version pinning e content trust documentato |

### C. PostgreSQL Database (7 controlli)
| Rif. IriusRisk | Controllo NIST | Oggetto | Azione Richiesta |
| :--- | :--- | :--- | :--- |
| `C-POSTGRESQL-CNT-POSTGRES-10` | **AU-12** | Database Auditing | Abilitare logging query e accessi sensibili |
| `C-POSTGRESQL-CNT-POSTGRES-04` | **SC-7** | Boundary Protection | Porta 5432 isolata solo su rete interna compose |
| `C-POSTGRESQL-CNT-POSTGRES-07` | **SC-5** | Rate limiting / Resource throttle | Configurare limite `max_connections` e pool HikariCP |
| `C-POSTGRESQL-CNT-POSTGRES-08`, `11` | **CP-9**, **SC-28** | Backup e crittografia at rest | Documentare policy di backup cifrato e volumi LUKS |
| `C-POSTGRESQL-CNT-POSTGRES-03`, `09` | **SC-8**, **IA-5** | TLS e Autenticazione avanzata | TLS su canale DB e RBAC rafforzato |

### D. File di Configurazione e Repository (9 controlli)
- `docker-compose.yml` & `nginx.conf`: Version pinning delle dipendenze (`SI-2`) e versionamento Git (`CM-8`).
- Repository GitHub: Branch protection (`AC-6`), commit signing GPG (`SI-7`), secret scanning (`IA-5`).
- HashiCorp Vault: Disabilitazione swap sull'host (`SC-28`) e TLS in produzione (`SC-8`).

---

## 4. Stato delle Modifiche al Codice (Working Tree Attuale)
Attualmente nel working tree ci sono 3 file modificati (compilazione testata con successo: `BUILD SUCCESS`):
1. `DashboardController.java`: Aggiunto endpoint server-side `@GetMapping("/operatore_botteghino_dashboard")`.
2. `operatore_botteghino_dashboard.html`: Sostituita chiamata AJAX `fetch('/components/lista-acquisti')` con rendering diretto Thymeleaf `fragments/componenti :: tabella_acquisti`.
3. `ComponentController.java`: Rimosso endpoint `/components/lista-acquisti` per evitare bypass della protezione UMA.

---

## 5. Prossimi Passi (Roadmap)
Alla ripresa del lavoro:
1. **Passo 1 (Codice):** Consolidare le modifiche attuali delle dashboard o procedere all'Hardening.
2. **Passo 2 (Hardening TO-BE):** 
   - Modificare `docker-compose.yml` e `Dockerfile` (copre 54 controlli NIST!).
   - Configurare CSRF, CORS e OWASP Dependency Check in Spring Boot (copre 3 controlli NIST).
3. **Passo 3 (Tesina):** Stendere i capitoli AS-IS, Gap Analysis e TO-BE utilizzando i dati strutturati di questo documento.

---

> **Istruzione per la nuova sessione AI:** 
> Se riavvii una nuova chat, scrivi semplicemente:
> *"Leggi il file `STATO_AVANZAMENTO.md` e dimmi da quale punto procediamo."*
