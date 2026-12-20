# Analisi della Sicurezza, Threat Modeling (NIST SP 800-53 v5) e Hardening dell'Infrastruttura secondo i Benchmark CIS

---

## 1. Introduzione e Obiettivi di Sicurezza

Nel contesto dello sviluppo di sistemi software critici e orientati alla sicurezza (*Security by Design* e *Defense-in-Depth*), l'adozione di metodologie formali di modellazione delle minacce e di standard industriali per la blindatura (*hardening*) dell'infrastruttura è un requisito imprescindibile.

Nel progetto **"Teatro Sicuro"**, la valutazione e l'innalzamento della postura di sicurezza (*security posture*) hanno integrato due pilastri complementari:
1. **Threat Modeling basato su NIST SP 800-53 v5:** tramite lo strumento di threat modeling **IriusRisk**, l'architettura a microservizi (Reverse Proxy Nginx, Identity Provider Keycloak, Backend Spring Boot, Database PostgreSQL, Directory LDAP e Secret Manager Vault) è stata analizzata rispetto al catalogo di sicurezza del **NIST SP 800-53 v5** (*Security and Privacy Controls for Information Systems and Organizations*).
2. **CIS Benchmarks (*Center for Internet Security*):** le linee guida consensuali più autorevoli a livello internazionale per la configurazione sicura dei singoli componenti tecnici. Nello specifico, sono stati adottati il **CIS Nginx Benchmark (v2.0+)** per il Reverse Proxy perimetrale e il **CIS Docker Benchmark (v1.6+)** per l'ambiente di orchestrazione e le immagini container.

Tale approccio congiunto consente di unire una visione di alto livello della conformità e del rischio (NIST) con prescrizioni operative concrete di configurazione di sistema (CIS).

---

## 2. Gap Analysis: Stato Attuale dell'Infrastruttura (AS-IS)

L'analisi sistematica condotta sul report IriusRisk (`countermeasures_biglietteria.csv`) e sui file di configurazione (`nginx.conf`, `Dockerfile`, `docker-compose.yml`, `application-dev.yml` e `SecurityConfig.java`) ha permesso di censire sia i presidi di sicurezza nativamente operativi, sia i gap di conformità aperti.

Su un totale di **108 controlli NIST generati dal Threat Model**:
* **26 controlli sono già conformi (*Implemented*, 24%):** presidi attivi derivanti dalle scelte architetturali di base.
* **9 controlli sono esclusi con motivazione tecnica (*Not Applicable*, 8%):** controlli non pertinenti al contesto (es. TLS applicativo su Spring Boot è gestito a monte da Nginx su rete interna isolata).
* **73 controlli rappresentano gap aperti (*Required*, 68%):** di questi, ben **54 controlli sono costituiti dalle medesime 9 regole Docker replicate sui 6 container** del sistema.

### 2.1 Presidi di Sicurezza Già Implementati (Stato AS-IS Conforme)
* **Protezione da SQL Injection tramite Spring Data JPA / Hibernate (NIST SI-10 / IriusRisk `C-POSTGRESQL-CNT-POSTGRES-02`):** l'accesso ai dati in PostgreSQL avviene tramite l'interfaccia `JpaRepository` (es. `UtenteRepository`, `AcquistoRepository`). Spring Data JPA e Hibernate traducono le interrogazioni in *Prepared Statements* (query parametrizzate precompilate dal driver JDBC). I dati immessi dagli utenti non sono mai concatenati come codice SQL grezzo, neutralizzando alla radice qualsiasi tentativo di SQL Injection.
* **Offuscamento dei metadati di versione (CIS Nginx 2.1.1):** la direttiva `server_tokens off;` è attiva in Nginx, inibendo l'identificazione della versione esatta del web server da scansioni di fingerprinting.
* **Deprecazione di protocolli crittografici obsoleti (CIS Nginx 4.1.1 / NIST SC-8):** la direttiva `ssl_protocols TLSv1.2 TLSv1.3;` vieta esplicitamente l'uso di SSLv3, TLS 1.0 e TLS 1.1.
* **Presenza di Security Headers chiave:** sono configurati header perimetrali HSTS (*Strict-Transport-Security* con `max-age=31536000`), `X-Frame-Options: DENY` (anti-Clickjacking), `X-Content-Type-Options: nosniff` (anti-MIME sniffing) e una *Content-Security-Policy* (CSP).
* **Rate Limiting perimetrale:** zona di limitazione richieste attiva (`limit_req_zone $binary_remote_addr zone=ratelimit:10m rate=10r/s`) a protezione da attacchi DoS di forza bruta.
* **Gestione Credenziali e Password Hashing avanzato (Keycloak - NIST IA-5, SC-12):** le password non risiedono nel database applicativo ma sono memorizzate in Keycloak con cifratura lenta **PBKDF2-SHA256** ad alto numero di iterazioni (27.500+ round), unitamente a criteri di *Brute Force Detection* con blocco temporaneo dell'utente.
* **Autorizzazione a Grana Fine (UMA / Keycloak Authorization Services - NIST AC-3, AC-6):** ogni risorsa e dashboard applicativa è subordinata alla verifica dinamica di permessi e policy UMA tramite Spring Security, attuando il principio del minimo privilegio.

### 2.2 Vulnerabilità e Gap Rilevati (Mancanze rispetto a NIST e CIS)

| Componente | Standard / Controllo | Stato Attuale (AS-IS) | Rischio di Sicurezza Associato |
| :--- | :--- | :--- | :--- |
| **Nginx** | **CIS 4.2.1 / NIST SC-8** (Cipher Suites) | Nessuna suite di cifratura specificata esplicitamente; utilizzo dei default di OpenSSL. | Possibile negoziazione di cifrari deboli (es. CBC o SHA-1) in ambienti legacy, vulnerabili ad attacchi crittografici. |
| **Nginx** | **CIS 2.3 / NIST SC-5** (Slowloris & Timeout) | Assenza di timeout restrittivi per corpo e intestazioni (`client_body_timeout`, `client_header_timeout`). | Vulnerabilità ad attacchi di tipo *Slowloris* (DoS a basso consumo di banda tramite connessioni HTTP mantenute aperte lentamente). |
| **Nginx** | **CIS 2.4 / NIST SC-5** (Buffer Overflow / Request Size) | Assenza del limite `client_max_body_size`. | Rischio di esaurimento memoria (OOM DoS) tramite l'invio di payload HTTP arbitrariamente grandi. |
| **Nginx** | **CIS 2.5.1 / NIST AC-3** (Restrizione Metodi HTTP) | Nessuna restrizione applicata ai verbi HTTP accettati. | Esposizione a metodi non necessari (es. `TRACE`, `DELETE`, `OPTIONS`) suscettibili di Cross-Site Tracing o abusi applicativi. |
| **Dockerfile** | **CIS Docker 4.1 / NIST PS-6** (Non-Root User) | L'applicazione Spring Boot viene eseguita con l'utente predefinito `root` (UID 0). | In caso di Remote Code Execution (RCE) sull'applicazione Java, l'attaccante acquisisce privilegi di root nel container, aumentando il rischio di container-escape. |
| **Docker Compose** | **CIS Docker 5.25 / NIST CM-6** (No New Privileges) | Assenza del flag di sicurezza `no-new-privileges:true`. | Rischio di *Privilege Escalation* interna tramite binari `setuid` o `setgid`. |
| **Docker Compose** | **CIS Docker 5.13 / NIST SA-10** (Localhost Binding) | Porte di servizi amministrativi (`5050` pgAdmin, `8090` phpLDAPadmin, `8200` Vault) legate a `0.0.0.0`. | Esposizione diretta dei pannelli di gestione a qualunque host presente sulla stessa rete (Wi-Fi, LAN aziendale). |
| **Docker Compose** | **CIS Docker 5.10 / NIST SC-6** (Resource Limits) | Assenza di limiti di CPU e RAM sui container (`mem_limit`). | Possibilità che un container compromesso o affetto da memory leak causi il denial-of-service dell'intero host fisico. |
| **Spring Boot** | **CIS / NIST SC-28** (Session Hardening) | Cookie di sessione privo dell'attributo `http-only` esplicito. | Vulnerabilità al furto del token/cookie di sessione tramite attacchi Cross-Site Scripting (XSS). |
| **Spring Boot** | **NIST SI-2 / OWASP Top 10** (CSRF Protection) | CSRF disabilitata nel filtro di sicurezza (`csrf.disable()`). | Vulnerabilità a richieste cross-site non autorizzate per azioni a mutazione di stato (acquisti, modifiche profilo). |
| **Maven / Build** | **NIST SA-3** (Supply Chain Security) | Assenza di scansione automatizzata delle vulnerabilità delle dipendenze terze. | Rischio di inclusione involontaria di librerie open-source affette da CVE note (Common Vulnerabilities and Exposures). |
| **Vault (Secret Mgr)** | **CIS Controls 5.4, 6.1 / NIST AC-6** (Least Privilege) | Applicazione autenticata come super-amministratore `root` con accesso completo a `sys/*`. | Rischio di *Privilege Escalation* e compromissione dell'intero gestore dei segreti in caso di violazione dell'app. |
| **Vault (Secret Mgr)** | **CIS Controls 3.11, 11.1 / NIST CP-9, SC-28** (Data at Rest & Recovery) | Vault in modalità dev (`server -dev`) con dati esclusivamente in memoria RAM volatile. | Mancata cifratura a riposo e perdita irreversibile di tutti i segreti e credenziali dinamiche al riavvio del container. |
| **Vault (Secret Mgr)** | **CIS Control 5.2 / NIST IA-5** (Authenticator Lifecycle) | Token master statico e perpetuo cablato nei file di configurazione (`docker-compose.yml`). | Mancanza di rotazione e scadenza delle credenziali macchina; assenza di tracciabilità dell'identità applicativa. |
| **Secret Management** | **CIS Docker 5.13 / NIST SA-10** (Secrets in VCS) | Assenza di isolamento tra modello di configurazione pubblico e credenziali locali private. | Rischio di *Secret Leakage* (fuga di credenziali) con commit accidentale di password o token nel repository Git. |


---

## 3. Piano di Hardening Proposto e Applicato (TO-BE)

Per sanare i gap evidenziati e garantire la piena aderenza ai benchmark CIS, si definiscono gli interventi correttivi suddivisi per componente.

---

### 3.1 Hardening del Reverse Proxy Nginx (`nginx.conf`)

#### A. Suite Crittografiche Sicure e Parametri di Sessione (CIS 4.2.1, 4.3.1)
Si impone l'adozione esclusiva di algoritmi crittografici che implementano la *Perfect Forward Secrecy* (PFS) basati su curve ellittiche (ECDHE) e cifratura autenticata (GCM / Poly1305), disabilitando i ticket di sessione non sicuri:

```nginx
# --- Hardening TLS secondo CIS Nginx 4.2.1 ---
ssl_ciphers 'ECDHE-ECDSA-AES128-GCM-SHA256:ECDHE-RSA-AES128-GCM-SHA256:ECDHE-ECDSA-AES256-GCM-SHA384:ECDHE-RSA-AES256-GCM-SHA384:DHE-RSA-AES128-GCM-SHA256:DHE-RSA-AES256-GCM-SHA384';
ssl_prefer_server_ciphers on;

# Ottimizzazione cache di sessione e revoca ticket TLS per garantire PFS
ssl_session_cache shared:SSL:10m;
ssl_session_timeout 10m;
ssl_session_tickets off;
```

#### B. Mitigazione Attacchi DoS e Slowloris (CIS 2.3.1, 2.4.1)
Si introducono limiti temporali severi per la ricezione di intestazioni e corpo delle richieste, unitamente alla delimitazione della dimensione massima accettabile:

```nginx
# --- Protezione Slowloris e DoS secondo CIS Nginx 2.3 / 2.4 ---
client_body_timeout 10s;
client_header_timeout 10s;
keepalive_timeout 65s;
send_timeout 10s;

# Limite di caricamento per prevenire esaurimento memoria
client_max_body_size 10M;
```

#### C. Whitelist dei Metodi HTTP (CIS 2.5.1)
Vengono esplicitamente autorizzati solo i metodi conformi alla logica dell'applicazione (`GET`, `POST`, `HEAD`), rigettando qualsiasi altro verbo con codice di stato HTTP `405 Method Not Allowed`:

```nginx
# --- Restrizione Metodi HTTP secondo CIS Nginx 2.5.1 ---
if ($request_method !~ ^(GET|POST|HEAD)$ ) {
    return 405;
}
```

#### D. Integrazione Header `Permissions-Policy`
In aggiunta agli header preesistenti, si introduce la direttiva moderna per revocare l'accesso hardware non necessario:

```nginx
add_header Permissions-Policy "geolocation=(), microphone=(), camera=()" always;
```

---

### 3.2 Hardening del Container Applicativo (`Dockerfile`)

#### Applicazione del Principio del Minimo Privilegio (CIS Docker 4.1)
Al fine di impedire l'esecuzione del processo Java come super-utente, lo stage di runtime viene riprogettato creando un gruppo e un utente dedicati a bassi privilegi (`appuser`, UID non root).

```dockerfile
# 2. Fase di Runtime (Runtime Stage)
FROM eclipse-temurin:17-jre-alpine

# Hardening CIS Docker 4.1: Creazione utente non privilegiato
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copia del file JAR con attribuzione dei permessi all'utente dedicato
COPY --from=build --chown=appuser:appgroup /app/target/*.jar /app/app.jar

# Esecuzione del processo come appuser (non-root)
USER appuser

EXPOSE 8080
CMD ["sh", "-c", "sleep 10 && java -jar /app/app.jar"]
```

---

### 3.3 Hardening dell'Ambiente di Orchestrazione (`docker-compose.yml`)

#### A. Prevenzione dell'Escalation di Privilegi (CIS Docker 5.25)
A tutti i container viene associata la configurazione di sicurezza `no-new-privileges:true`, che inibisce alle chiamate di sistema (es. `execve`) la facoltà di guadagnare nuovi privilegi.

```yaml
services:
  app_server:
    security_opt:
      - no-new-privileges:true
```

#### B. Isolamento delle Interfacce di Amministrazione (CIS Docker 5.13)
Le porte di servizi con finalità di gestione e amministrazione (pgAdmin, phpLDAPadmin, Keycloak e Vault) non vengono più aperte su `0.0.0.0`, bensì legate rigidamente all'interfaccia di loopback `127.0.0.1`. In questo modo, l'accesso resta riservato esclusivamente all'amministratore locale dell'host:

```yaml
services:
  pgadmin:
    ports:
      - "127.0.0.1:5050:80"

  phpldapadmin:
    ports:
      - "127.0.0.1:8090:80"

  vault_server:
    ports:
      - "127.0.0.1:8200:8200"
```

#### C. Assegnazione di Limiti di Risorsa (CIS Docker 5.10)
Per prevenire scenari di *Resource Starvation* dell'host, vengono definiti limiti massimi sull'utilizzo della memoria RAM:

```yaml
services:
  app_server:
    mem_limit: 768m
  nginx:
    mem_limit: 256m
  db_server:
    mem_limit: 512m
```

---

### 3.4 Hardening Applicativo Spring Boot e Software Supply Chain

#### A. Blindatura dei Cookie di Sessione Servlet (`application-dev.yml` - NIST SC-28)
I cookie di sessione gestiti dal container Tomcat incorporato in Spring Boot vengono configurati per garantire l'inaccessibilità totale da codice JavaScript client-side:

```yaml
server:
  servlet:
    session:
      cookie:
        http-only: true   # Previene furto di sessione via XSS (OWASP / CIS)
        secure: true      # Trasmesso esclusivamente su canale HTTPS
        same-site: lax    # Mitigazione anti-CSRF
```

#### B. Attivazione della Protezione CSRF (`SecurityConfig.java` - NIST SI-2)
In ambiente di produzione, la disattivazione del filtro CSRF espone le richieste a mutazione di stato (es. acquisto biglietti, sottoscrizione o recesso abbonamento). Si riattiva la protezione configurando il repository di token leggibile dal client:

```java
http.csrf(csrf -> csrf
    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
);
```

#### C. Scansione Vulnerabilità della Supply Chain nel Build (`pom.xml` - NIST SA-3)
Per prevenire l'inclusione di dipendenze open-source affette da vulnerabilità note (CVE), viene integrato nel ciclo di build Maven il plugin ufficiale **OWASP Dependency-Check**:

```xml
<plugin>
    <groupId>org.owasp</groupId>
    <artifactId>dependency-check-maven</artifactId>
    <version>9.0.9</version>
    <executions>
        <execution>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

---

### 3.5 Hardening della Gestione dei Segreti con HashiCorp Vault

#### A. Gap Analysis e Mancanze rispetto al Framework CIS e NIST
Nella configurazione di partenza ordinaria (ambiente di sviluppo standard), il secret manager HashiCorp Vault è eseguito con il flag `server -dev` e interrogato dall'applicazione Spring Boot tramite il token master predefinito `root`. Tale impostazione, sebbene diffusa per rapidità di prototipazione, vìola molteplici raccomandazioni cogenti dei benchmark di sicurezza industriali:

1. **Violazione del Principio del Minimo Privilegio (CIS Control 5.4, 6.1 / NIST AC-6):**  
   L'applicazione backend possiede la credenziale globale `root`, acquisendo la facoltà di compiere qualsiasi operazione amministrativa sul sistema (es. creare nuove policy, alterare i motori crittografici, leggere e cancellare i segreti di altri microservizi). In caso di Remote Code Execution (RCE) o vulnerabilità applicativa, l'attaccante ottiene l'accesso distruttivo a tutto il patrimonio crittografico dell'organizzazione.
2. **Violazione della Gestione delle Credenziali Macchina (CIS Control 5.2 / NIST IA-5):**  
   Il token master `root` è una credenziale statica, perpetua (priva di scadenza o TTL) e non tracciabile. Non esiste alcuna separazione di identità tra i diversi client applicativi, precludendo l'audit trail univoco degli accessi (NIST AU-2).
3. **Violazione della Protezione dei Dati a Riposo e Business Continuity (CIS Control 3.11, 11.1 / NIST CP-9, SC-28):**  
   La modalità `server -dev` costringe Vault all'uso esclusivo del backend di storage in-memory (`inmem`), residente nella memoria RAM volatile. Al riavvio del container Docker o dell'host fisico, tutti i motori, le chiavi crittografiche e i segreti svaniscono irreversibilmente, azzerando la continuità operativa del servizio e impedendo il disaster recovery.
4. **Esposizione delle Credenziali nei Sistemi di Controllo Versione (CIS Docker 5.13 / NIST SA-10):**  
   Il token master è cablato staticamente all'interno dei file dichiarativi dell'infrastruttura (`docker-compose.yml`), esponendo il sistema a fughe di credenziali (*Secret Leakage*) qualora il repository venga condiviso o reso pubblico.

---

#### B. Architettura della Transizione: Dal Modello AS-IS al Modello TO-BE

Per colmare integralmente i gap rilevati, è stata progettata e implementata l'architettura hardened target articolata su cinque direttrici tecniche:

```
┌─────────────────────────────────────────────────────────────────────────────┐
│ 1. STORAGE PERSISTENTE CIFRATO (vault.hcl)                                  │
│    Sostituzione di 'server -dev' con file HCL e volume su disco persistente │
│    (NIST CP-9 / CIS Control 3.11).                                          │
├─────────────────────────────────────────────────────────────────────────────┤
│ 2. KEYRING MASTER E PROCEDURA DI UNSEAL (Shamir Secret Sharing)             │
│    Stato Sealed a protezione dei dati a riposo. Sblocco esplicito con soglia│
│    crittografica prima dell'avvio operativo (NIST SC-28).                   │
├─────────────────────────────────────────────────────────────────────────────┤
│ 3. AUTENTICAZIONE M2M CON APPROLE (Least Privilege)                        │
│    Handshake sicuro disaccoppiato tramite Role ID e Secret ID.              │
│    Rilascio di token applicativo effimero (TTL 1h) con auto-rinnovo         │
│    (NIST AC-6, IA-5 / CIS Control 5.2, 5.4).                                │
├─────────────────────────────────────────────────────────────────────────────┤
│ 4. ARCHITETTURA A DUE STADI DI SPRING BOOT                                  │
│    - Fase 0 (bootstrap.yml): autenticazione AppRole e download segreti.     │
│    - Fase 1 (application-dev.yml / application-prod.yml): avvio servizi.   │
├─────────────────────────────────────────────────────────────────────────────┤
│ 5. ISOLAMENTO DEI SEGRETI AMBIENTALI (.env e .gitignore)                    │
│    Nessun segreto committato su Git; modello pubblico (.env.example)        │
│    e credenziali reali segregate su host locale (NIST SA-10).               │
└─────────────────────────────────────────────────────────────────────────────┘
```

##### 1. Configurazione del Backend di Storage su File System (`vault.hcl`)
Viene eliminata l'esecuzione in RAM. Il server viene configurato tramite il file dichiarativo `vault.hcl`, agganciato a un volume Docker permanente:
```hcl
storage "file" {
  path = "/vault/data"
}

listener "tcp" {
  address     = "0.0.0.0:8200"
  tls_disable = 1
}

ui = true
disable_mlock = true
```
* **Impatto CIS 3.11 / 11.1:** Tutti i dati crittografici risiedono cifrati su disco (*Encrypted Data-at-Rest*). Al riavvio dell'infrastruttura, le policy, i motori e i segreti vengono preservati senza alcuna perdita.

##### 2. Keyring Crittografico e Procedura di Sblocco (*Unseal*)
A differenza della modalità dev che si apre da sola in memoria, un'istanza conforme a CIS parte rigidamente in stato **Sigillato (*Sealed*)**. La chiave master di cifratura viene suddivisa secondo l'algoritmo matematico di **Shamir Secret Sharing**:
* All'avvio, qualsiasi richiesta HTTP verso Vault riceve `503 Service Unavailable (Vault is sealed)`.
* L'operatore designato fornisce la chiave di sblocco:
  ```bash
  docker exec vault_server vault operator unseal <unseal_key>
  ```
* Una volta raggiunto il quorum, la chiave master viene ricostruita in memoria volatile e il server transita a `Sealed: false`, rendendo disponibili le API ai client autorizzati.

##### 3. Autenticazione M2M AppRole e Policy a Minimo Privilegio
Si implementa il pattern Machine-to-Machine **AppRole**:
1. **Definizione della Policy Restrittiva (`biglietteria-policy`):** concede esclusivamente la lettura dei percorsi strettamente necessari:
   ```hcl
   path "secret/data/biglietteria" {
     capabilities = ["read"]
   }
   path "database/creds/biglietteria-dyn" {
     capabilities = ["read"]
   }
   ```
2. **Generazione delle Credenziali Disaccoppiate:**
   * **Role ID:** identificatore pubblico dell'applicazione (assimilabile a uno username di macchina).
   * **Secret ID:** credenziale riservata con scadenza temporale (assimilabile a una password effimera).
3. **Login Handshake e Ciclo di Vita del Token:**
   All'avvio, Spring Boot contatta `/v1/auth/approle/login` presentando la coppia `Role ID` + `Secret ID`. Vault valida le credenziali ed emette un token client temporaneo (durata: 1 ora) vincolato alla sola `biglietteria-policy`. Spring Boot attiva un thread periodico (`LifecycleAwareSessionManager`) che rinnova automaticamente il token prima della scadenza. Qualora il token venisse intercettato da un attaccante, esso decade automaticamente e non conferisce alcun privilegio di amministrazione globale.

##### 4. Architettura di Bootstrap e Separazione degli Ambienti in Spring Boot
L'integrazione di Vault nell'applicazione Java è stata ingegnerizzata a due stadi mediante Spring Cloud:
* **Fase 0 (Pre-Initialization - `bootstrap.yml`):**  
  È il primissimo file interpretato dal framework, prima ancora che il database PostgreSQL, JPA o i controller vengano creati. La configurazione adotta parametri dinamici con fallback sicuro:
  ```yaml
  spring:
    cloud:
      vault:
        authentication: ${SPRING_CLOUD_VAULT_AUTHENTICATION:token}
        token: ${SPRING_CLOUD_VAULT_TOKEN:root}
        app-role:
          role-id: ${SPRING_CLOUD_VAULT_APP_ROLE_ROLE_ID:}
          secret-id: ${SPRING_CLOUD_VAULT_APP_ROLE_SECRET_ID:}
        host: ${SPRING_CLOUD_VAULT_HOST:vault_server}
        port: ${SPRING_CLOUD_VAULT_PORT:8200}
        kv:
          enabled: true
          backend: secret
          default-context: biglietteria
  ```
  Questo meccanismo assicura la **piena retrocompatibilità**: in assenza di variabili d'ambiente il sistema si avvia con i default di sviluppo, mentre in presenza delle variabili AppRole esegue il login cifrato M2M.
* **Fase 1 (Application Context - `application-dev.yml` / `application-prod.yml`):**  
  Una volta che i segreti sono stati iniettati nell'ambiente di Spring da `bootstrap.yml`, l'applicazione attiva il profilo specificato dalla variabile `SPRING_PROFILES_ACTIVE` (es. `dev` o `prod`). Le password non sono scritte in chiaro nei file di configurazione, ma utilizzano placeholder risolti dinamicamente (es. `client-secret: ${keycloak.client-secret}`).

##### 5. Protezione dei Segreti Sensibili nel Controllo Versione (NIST SA-10)
Per eliminare alla radice il rischio di esposizione accidentale delle credenziali su repository Git:
* Il file locale [`.env`](file:///home/stefano/biglietteria/biglietteria/.env) ospita i valori reali delle credenziali (`SPRING_CLOUD_VAULT_APP_ROLE_ROLE_ID`, `SPRING_CLOUD_VAULT_APP_ROLE_SECRET_ID`) ed è rigorosamente escluso dal versionamento tramite regola dedicata in [`.gitignore`](file:///home/stefano/biglietteria/biglietteria/.gitignore).
* Il file pubblico [`.env.example`](file:///home/stefano/biglietteria/biglietteria/.env.example) funge da modello documentale standard, contenente i segnaposto fittizi per consentire la replica trasparente dell'infrastruttura senza diffusione di segreti operativi.

##### 6. Motore dei Segreti Dinamici per Database e Analisi della Sicurezza del "Security Broker" (NIST AC-6, IA-5, CIS PostgreSQL)
L'abilitazione del motore segreti `database` implementa il pattern architetturale del **Security Broker**:

```
┌─────────────────┐       1. Richiesta Credenziali        ┌──────────────────────┐
│   Spring Boot   │ ────────────────────────────────────> │   HashiCorp Vault    │
│  (AppRole M2M)  │ <──────────────────────────────────── │  (Security Broker)   │
└─────────────────┘       2. Credenziale Effimera         └──────────┬───────────┘
         │               (v-approle-bigliette-... TTL 12h)           │
         │                                                           │ 0. Connessione Master
         │ 3. Connessione SQL con Utente Temporaneo                  │    (dev_user / CREATEROLE)
         ▼                                                           ▼
┌────────────────────────────────────────────────────────────────────────┐
│                          PostgreSQL Database                           │
│   - Utente Master isolato su Vault (inesistente nell'applicazione)     │
│   - Utente effimero generato da Vault: permessi DML minimi su public   │
│   - Revoca automatica dell'utente e chiusura connessioni a scadenza    │
└────────────────────────────────────────────────────────────────────────┘
```

1. **Risoluzione del Rischio della Credenziale Master Statica:**
   * **Stato AS-IS:** l'applicazione backend conteneva nei file di configurazione (`application-dev.yml` o variabili d'ambiente) l'utente amministrativo permanente del database (`dev_user` / `dev_password`). In caso di compromissione applicativa (es. Server-Side Request Forgery, Remote Code Execution, dump della memoria della JVM o esposizione involontaria dei log), l'attaccante otteneva accesso perpetuo e indiscriminato all'intera base dati.
   * **Stato TO-BE:** la credenziale master del database non viene **mai** trasmessa né resa nota all'applicazione Spring Boot. Essa risiede esclusivamente all'interno dello storage cifrato di Vault (`database/config/postgres-dyn`). L'applicazione riceve esclusivamente un'identità temporanea (`v-approle-...`) generata con algoritmo Just-In-Time (JIT), dotata di Time-To-Live limitato (12 ore) e vincolata ai soli comandi strettamente necessari (`SELECT, INSERT, UPDATE, DELETE` sulle tabelle applicative, priva di diritti DDL e priva di `CREATEROLE`).
2. **Segregazione delle Policy e Least Privilege (NIST AC-6):**
   L'AppRole applicativo `biglietteria-app` è rigidamente confinato alla policy restrittiva `biglietteria-policy`. Tale policy consente la sola lettura dell'endpoint di emissione credenziali:
   ```hcl
   path "database/creds/biglietteria-dyn" {
     capabilities = ["read"]
   }
   ```
   Qualsiasi tentativo da parte dell'applicazione (o di un attaccante che ne assuma il controllo) di interrogare la configurazione interna del database (`GET /v1/database/config/*`) o di manomettere le regole di creazione viene categoricamente intercettato e respinto dal motore di autorizzazione di Vault con **`HTTP 403 Forbidden`**.
3. **Hardening dell'Account di Provisioning (CIS PostgreSQL & NIST IA-5):**
   * **Principio di Separazione dei Ruoli:** l'account di provisioning impiegato da Vault non è il superuser di sistema `postgres`, bensì un account di servizio con il solo privilegio `CREATEROLE`, confinato al database applicativo `biglietteria_db`.
   * **Rotazione Crittografica Automatica (Zero Human Knowledge):** Vault include nativamente la funzionalità di rotazione crittografica della password master (`vault write -f database/rotate-root/postgres-dyn`). All'atto della configurazione, Vault sovrascrive la password dell'utente di provisioning con una stringa pseudo-casuale ad alta entropia (64 caratteri) memorizzata unicamente nel keyring crittografico. Da questo momento, **nessun operatore umano conosce la password master**, eliminando il vettore d'attacco *Insider Threat* e garantendo che solo il processo di Vault possa emettere identità di accesso.

---

## 4. Matrice di Valutazione dell'Impatto sulla Sicurezza

Il seguente prospetto sintetizza il miglioramento della postura di sicurezza (*Security Posture*) ottenuto a valle delle modifiche proposte e dei presidi convalidati:

| Minaccia / Vettore d'Attacco | Stato Iniziale (AS-IS) | Stato Mitigato (TO-BE Hardened) | Standard e Controlli Coinvolti |
| :--- | :--- | :--- | :--- |
| **SQL Injection (Manipolazione Dati)** | Già protetto tramite Spring Data JPA / Hibernate e Prepared Statements | Confermato nativamente privo di vulnerabilità | **NIST SI-10** |
| **Intercettazione e Decifratura Traffico (MitM)** | Rischio di debolezza con suite predefinite | Solo suite Forward Secrecy (ECDHE-GCM) senza session ticket riutilizzabili | **NIST SC-8 / CIS Nginx 4.2.1** |
| **Denial of Service (Slowloris / Buffer Overflow)** | Rischio di saturazione worker e memoria | Timeout a 10s e body limit a 10MB | **NIST SC-5 / CIS Nginx 2.3, 2.4** |
| **Container Breakout & Host Takeover** | Esecuzione come root; privilegi ereditabili | Esecuzione con utente `appuser` non privilegiato e `no-new-privileges` | **NIST PS-6, CM-6 / CIS Docker 4.1, 5.25** |
| **Esposizione Non Autorizzata Tool di Gestione** | Console aperte su tutta la rete locale | Binding esclusivo su interfaccia `127.0.0.1` | **NIST SA-10, SC-7 / CIS Docker 5.13** |
| **Host Resource Starvation (Anti-DoS)** | Nessun limite di RAM/CPU per i container | Limiti stringenti (`mem_limit`) su tutti i container del compose | **NIST SC-6 / CIS Docker 5.10** |
| **Session Hijacking via XSS** | Cookie vulnerabile a lettura DOM | Aggiunta flag `HttpOnly`, `Secure` e `SameSite=Lax` | **NIST SC-28 / CIS Session Hardening** |
| **Cross-Site Request Forgery (CSRF)** | CSRF disabilitata per comodità di sviluppo | Token CSRF attivo sincronizzato con form Thymeleaf | **NIST SI-2 / OWASP Top 10** |
| **Vulnerabilità delle Librerie Terze (CVE)** | Nessuna verifica automatica nel build | Plugin OWASP Dependency-Check integrato in Maven | **NIST SA-3** |
| **Privilege Escalation su Secret Manager** | Applicazione autenticata con token master `root` | Autenticazione M2M **AppRole** limitata a sola lettura | **NIST AC-6, IA-5** |
| **Perdita Segreti al Riavvio di Vault** | Memoria volatile in-memory (`server -dev`) | Storage persistente cifrato su volume (`storage "file"`) | **NIST CP-9, SC-28** |

---

## 5. Validazione Sperimentale di Laboratorio: Implementazione di AppRole e Storage Persistente su Vault

Al fine di validare sul campo l'efficacia del modello di sicurezza proposto per la gestione dei segreti prima dell'integrazione nell'ambiente principale, è stato predisposto un ambiente di laboratorio isolato (*sandbox*).

### 5.1 Configurazione dell'Infrastruttura di Test
L'istanza di test è stata configurata tramite un file HCL (`vault.hcl`) vincolato a storage su file system persistente:
```hcl
storage "file" {
  path = "/vault/data"
}

listener "tcp" {
  address     = "0.0.0.0:8200"
  tls_disable = 1
}

ui = true
disable_mlock = true
```

Il container è stato istanziato in modalità non-dev su porta dedicata `8201` per garantire il completo disaccoppiamento:
```yaml
services:
  vault_test_server:
    image: hashicorp/vault:1.15
    container_name: vault_test_server
    ports:
      - "8201:8200"
    volumes:
      - ./config/vault.hcl:/vault/config/vault.hcl:ro
      - vault_test_data:/vault/data
    command: server
```

### 5.2 Registro delle Operazioni e Riscontri Sperimentali

#### A. Verifica dello Stato Sigillato (Sealed State)
All'avvio, l'interrogazione dello stato tramite CLI attesta l'avvio della crittografia di protezione a riposo:
```bash
docker exec vault_test_server vault status
```
```text
Key                Value
---                -----
Seal Type          shamir
Initialized        false
Sealed             true
Storage Type       file
Version            1.15.6
```
*Esito:* il backend è confermato di tipo `file` (persistente su volume) e lo stato è `Sealed: true`, a riprova che i dati memorizzati sono cifrati e inaccessibili prima dello sblocco.

#### B. Inizializzazione e Sblocco Crittografico (Shamir Unseal)
Inizializzazione del keyring e sblocco tramite la chiave master generata:
```bash
docker exec vault_test_server vault operator init -key-shares=1 -key-threshold=1 -format=json
docker exec vault_test_server vault operator unseal <UNSEAL_KEY>
```
*Credenziali amministrative di laboratorio (redatte per sicurezza):*
- **Chiave di Unseal (Shamir Quorum 1/1):** `<UNSEAL_KEY>`
- **Initial Root Token:** `<ROOT_TOKEN>`

```text
Key             Value
---             -----
Initialized     true
Sealed          false
Storage Type    file
```
*Esito:* Vault transita allo stato operativo `Sealed: false`, abilitando le API applicative.

#### C. Configurazione della Policy di Minimo Privilegio e Creazione dell'AppRole
Configurazione del motore KV, creazione della regola restrittiva e generazione delle credenziali applicative:
```bash
# Inserimento segreto applicativo
vault secrets enable -path=secret kv-v2
vault kv put secret/biglietteria password_db="super_segreta_123" pippo="ciao_da_approle"

# Scrittura della policy ACL di sola lettura
echo 'path "secret/data/biglietteria" { capabilities = ["read"] }' > /tmp/policy.hcl
vault policy write biglietteria-policy /tmp/policy.hcl

# Attivazione AppRole e creazione del ruolo con vincolo alla policy
vault auth enable approle
vault write auth/approle/role/biglietteria-app \
    token_policies="biglietteria-policy" \
    token_ttl=1h \
    token_max_ttl=4h

# Estrazione delle credenziali M2M
ROLE_ID=$(vault read -field=role_id auth/approle/role/biglietteria-app/role-id)
SECRET_ID=$(vault write -f -field=secret_id auth/approle/role/biglietteria-app/secret-id)
```
*Esito:* Vault ha generato le credenziali applicative:
- **Role ID:** `<ROLE_ID>`
- **Secret ID:** `<SECRET_ID>`

#### D. Simulazione dell'Handshake di Login (La "Bussata" di Spring Boot)
Simulazione della richiesta REST effettuata da Spring Cloud Vault all'endpoint `/v1/auth/approle/login`:
```http
POST /v1/auth/approle/login HTTP/1.1
Host: localhost:8201
Content-Type: application/json

{
  "role_id": "<ROLE_ID>",
  "secret_id": "<SECRET_ID>"
}
```
*Risposta di Vault:*
```text
LOGIN OK!
Token Client emesso: hvs.CAES... (durata: 1h)
Policy associate: ['biglietteria-policy', 'default'] (NON root!)
```
*Esito:* il login avviene con successo e il token emesso possiede esclusivamente la policy applicativa `biglietteria-policy`, priva di permessi amministrativi.

#### E. Test di Sicurezza (Positive e Negative Testing)
1. **Lettura Autorizzata (Test Positivo):**  
   Richiesta di lettura su `GET /v1/secret/data/biglietteria` con header `X-Vault-Token`.  
   *Risultato:* `200 OK`, dati recuperati con successo (`password_db = super_segreta_123`).
2. **Tentativo di Scrittura / Manomissione Non Autorizzata (Test Negativo):**  
   Tentativo di scrittura o alterazione su `POST /v1/secret/data/biglietteria` con il token applicativo.  
   *Risultato:* **`HTTP 403 Forbidden (Permission Denied)`**.  
   *Evidenza di sicurezza:* il motore di autorizzazione di Vault ha intercettato e bloccato il tentativo di violazione, attestando il pieno rispetto del principio di *Least Privilege*.

#### F. Verifica della Resilienza e Persistenza su Disco
Per verificare l'eliminazione della volatilità, è stato eseguito il riavvio forzato del container Docker:
```bash
docker restart vault_test_server
docker exec vault_test_server vault operator unseal B8zSKWtxvkdLGSZwuHdyczZhjgtz4PTnhs7M0fVc+L4=
```
*Risultato:* al riavvio, il volume fisico ha mantenuto integralmente le configurazioni del motore dei segreti, le policy, l'AppRole e i dati cifrati. Il successivo login con `Role ID` e `Secret ID` ha avuto esito positivo immediato **senza richiedere alcuna riconfigurazione o riscrittura dei dati**.

#### G. Convalida Empirica dell'Handshake di Spring Cloud Vault con AppRole
A coronamento del collaudo, è stata eseguita la verifica sul campo avviando il runtime di Spring Boot caricando le variabili ambientali di AppRole dal file protetto `.env`:
```bash
export $(cat .env | grep -v '^#' | xargs) && ./mvnw spring-boot:run
```
*Evidenza nei log ufficiali di Spring Boot (Fase 0 di Bootstrap):*
```text
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.3.4)

2026-10-24T11:39:33.852+02:00  INFO 88050 --- [biglietteria] [main] o.s.v.a.LifecycleAwareSessionManager     : Scheduling Token renewal
2026-10-24T11:39:33.864+02:00  INFO 88050 --- [biglietteria] [main] b.c.PropertySourceBootstrapConfiguration : Located property source: [BootstrapPropertySource {name='bootstrapProperties-secret/biglietteria'}]
```
*Evidenza incrociata registrata sul server Vault (`docker logs vault_test_server`):*
```text
2026-10-24T09:39:34.120Z [INFO]  expiration: revoked lease: lease_id=auth/approle/login/h7bc15bb...
```
*Valore probatorio:*
1. La riga `Scheduling Token renewal` certifica l'emissione del token client limitato da parte di Vault su porta `8201` e la contestuale attivazione del meccanismo di rinnovo automatico a ciclo continuo da parte di Spring Cloud.
2. La riga `Located property source` comprova l'avvenuto scaricamento e iniezione in memoria delle credenziali LDAP e Keycloak a partire dal motore KV di Vault, attuando la piena transizione ad AppRole con esclusione definitiva del token `root`.

#### H. Convalida Empirica dei Segreti Dinamici Database con AppRole
A completamento della transizione, è stato attivato e collaudato il motore `database` con la creazione di credenziali Just-In-Time (JIT) per PostgreSQL:

1. **Configurazione del motore su Vault:**
   ```bash
   vault secrets enable -path=database database
   vault write database/config/postgres-dyn \
       plugin_name=postgresql-database-plugin \
       allowed_roles="biglietteria-dyn" \
       connection_url="postgresql://{{username}}:{{password}}@db_server:5432/biglietteria_db?sslmode=disable" \
       username="dev_user" \
       password="<DB_PASSWORD>"
   vault write database/roles/biglietteria-dyn \
       db_name=postgres-dyn \
       creation_statements="CREATE ROLE \"{{name}}\" WITH LOGIN PASSWORD '{{password}}' VALID UNTIL '{{expiration}}'; \
                            GRANT CONNECT ON DATABASE biglietteria_db TO \"{{name}}\"; \
                            GRANT USAGE ON SCHEMA public TO \"{{name}}\"; \
                            GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO \"{{name}}\"; \
                            GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO \"{{name}}\";" \
       default_ttl="12h" \
       max_ttl="24h"
   ```

2. **Generazione e verifica dell'utente effimero tramite AppRole:**
   L'AppRole applicativo `biglietteria-app` ha effettuato la lettura delle credenziali dinamiche:
   ```text
   Key                Value
   ---                -----
   lease_id           database/creds/biglietteria-dyn/Hnvznyc5v2Sf59Ho2wwSD384
   lease_duration     12h
   lease_renewable    true
   password           2--hDp1XqwwBpTrBr8RQ
   username           v-approle-bigliett-xo8NSYeiWjubi3Qj3PTi-1793563906
   ```
   Interrogando il catalogo ruoli di PostgreSQL (`\du`), l'utente risulta creato con scadenza calcolata a 12 ore esatte (`Password valid until <timestamp + 12h>`).

3. **Integrazione in Spring Boot (Doppio Bootstrap PropertySource):**
   Avviando Spring Boot con `SPRING_CLOUD_VAULT_DATABASE_ENABLED=true`:
   ```text
   2026-11-01T21:25:35.400+01:00  INFO 32595 --- [biglietteria] [main] o.s.v.a.LifecycleAwareSessionManager     : Scheduling Token renewal
   2026-11-01T21:25:35.445+01:00  INFO 32595 --- [biglietteria] [main] b.c.PropertySourceBootstrapConfiguration : Located property source: [BootstrapPropertySource {name='bootstrapProperties-secret/biglietteria'}, BootstrapPropertySource {name='bootstrapProperties-database with Role biglietteria-dyn'}]
   ```
   *Evidenza probatoria:* Spring Cloud Vault effettua l'handshake AppRole e inietta contestualmente sia i segreti statici (`secret/biglietteria`), sia le credenziali dinamiche effimere (`database with Role biglietteria-dyn`), completando la transizione zero-trust all'infrastruttura di produzione.

---

## 6. Identità federata con Keycloak e Google

### 6.1 Obiettivo della federazione e Single Sign-On

Un utente di *Teatro Sicuro* può scegliere «Accedi con Google» e ritrovare i propri acquisti nella biglietteria. Come fa l'applicazione a riconoscerlo senza conoscere la sua password Google? La risposta sta in due relazioni di fiducia. Keycloak accetta da Google informazioni sull'identità autenticata. La biglietteria, a sua volta, riconosce l'identità che Keycloak le presenta nel realm `biglietteria`, ossia il dominio in cui gestisce utenti, client e ruoli.

La **federazione** consente di utilizzare un'identità gestita da un altro sistema. Il **Single Sign-On** (SSO) consente di riutilizzare una sessione di autenticazione già attiva. Per esempio, Google può riconoscere una sessione aperta nel browser e proporre la scelta dell'account senza richiedere nuovamente la password. Anche Keycloak gestisce una propria sessione SSO. La scadenza di una sessione e la revoca del consenso OAuth sono operazioni distinte.

### 6.2 Utenti locali, directory LDAP e Identity Brokering

| Modalità | Come Keycloak riconosce l'utente | Dove avviene la verifica delle credenziali |
|---|---|---|
| Account locale | Consulta l'account del realm | In Keycloak |
| User Federation con OpenLDAP | Usa il provider LDAP configurato per accedere alla directory | Nella directory LDAP per le credenziali LDAP |
| Identity Brokering con Google | Reindirizza il browser a Google e associa l'identità restituita a un account del realm | Presso Google |

Nel terzo caso Keycloak svolge il ruolo di **broker**, cioè di intermediario tra due sistemi di identità. Google gestisce l'autenticazione dell'account esterno. Il realm rimane responsabile dell'identità presentata alla biglietteria e dei ruoli applicativi.

### 6.3 OAuth 2.0 e OpenID Connect

OAuth 2.0 disciplina il rilascio di autorizzazioni per accedere a risorse. OpenID Connect (OIDC) aggiunge un livello di autenticazione. Nel progetto lo scope `openid` richiede il flusso OIDC, mentre `profile` ed `email` richiedono informazioni sul profilo e sull'indirizzo di posta.

| Elemento | Funzione nel flusso |
|---|---|
| Authorization code | Codice temporaneo monouso che il browser consegna al client tramite un reindirizzamento. Il server lo scambia con i token. |
| ID token | Comunica al client l'identità autenticata. Tra le informazioni rilevanti figurano l'emittente (`iss`), il soggetto (`sub`), il destinatario (`aud`) e la scadenza (`exp`). |
| Access token | Consente di accedere alle risorse autorizzate. Quello emesso da Keycloak contiene anche i ruoli utilizzati dalla biglietteria. |
| `state` | Consente al client di correlare una risposta alla richiesta di login avviata nella stessa sessione e contribuisce alla protezione contro il CSRF. |

Il client ID identifica l'applicazione registrata. Il client secret autentica il client riservato nello scambio tra server. L'utente inserisce le eventuali credenziali Google sulla pagina di Google.

### 6.4 Due registrazioni e due indirizzi di ritorno

La stessa istanza di Keycloak agisce da **client verso Google** e da **provider verso Spring Boot**. Ciascun client ha credenziali proprie e un indirizzo al quale ricevere il codice, detto *redirect URI* o *callback*.

| Provider che emette il codice | Client che lo riceve | Callback esterno del laboratorio |
|---|---|---|
| Google | `keycloak-biglietteria` in Google Cloud | `https://localhost/realms/biglietteria/broker/google/endpoint` |
| Keycloak | `biglietteria` nel realm omonimo | `https://localhost/login/oauth2/code/keycloak` |

Il primo percorso termina sul broker e il secondo su Spring Security. Nginx espone entrambi su HTTPS. In [nginx.conf](nginx/nginx.conf) la regola per `/realms/` inoltra il primo a Keycloak e comunica il protocollo esterno tramite `X-Forwarded-Proto`. La regola generale instrada il secondo verso l'applicazione. Il [diagramma di sequenza 07](diagrammi_threat_modeling/07_seq_keycloak_completo_google_federation.pdf) mostra le interazioni complete.

### 6.5 Configurazione del progetto Google Cloud

La procedura seguente ricostruisce l'integrazione a partire dalla schermata di Google Cloud e dalla configurazione persistita. Descrive come riprodurla in laboratorio. Nel progetto esistente il client è già registrato.

1. Nel realm `biglietteria` aprire **Identity providers → Google** e individuare il redirect URI generato con alias `google`. Controllare che corrisponda all'indirizzo HTTPS pubblico riportato nella prima riga della tabella.
2. In Google Cloud selezionare il progetto `biglietteria-sso`. Per una nuova installazione configurare la schermata di consenso e il pubblico in **Google Auth Platform**, aggiungendo gli account di prova se richiesti dalla modalità di pubblicazione.
3. In **Client** creare un client di tipo **Applicazione web** con nome `keycloak-biglietteria`. Inserire il callback del broker tra gli URI di reindirizzamento autorizzati e salvare.

La console mostra anche `https://localhost` tra le origini JavaScript autorizzate. Questo campo identifica un'origine web. L'indirizzo completo di ritorno, comprensivo del percorso, si configura separatamente.

### 6.6 Credenziali del client Google

Dopo la registrazione, trasferire il client ID e il client secret nei campi corrispondenti del provider Google in Keycloak. Conservare il segreto fuori dal repository e dalle evidenze sperimentali. Le credenziali OAuth di Spring Boot riguardano il secondo rapporto di fiducia e rimangono separate.

La schermata di Google Cloud del 20 dicembre 2026 mostra un client web con segreto attivo e un solo callback autorizzato. Il confronto in sola lettura con il campo `clientId` del broker ha confermato la corrispondenza esatta degli identificativi. La verifica del segreto si è limitata alla sua presenza in Keycloak e allo stato mostrato da Google.

### 6.7 Configurazione del provider in Keycloak

In **Identity providers → Google** completare la configurazione e salvare. I valori rilevati nel database di Keycloak 26.5.4 sono riportati di seguito.

| Impostazione | Valore rilevato | Effetto |
|---|---|---|
| Provider e alias | `google` | Identifica il connettore e determina il segmento del callback. |
| Enabled | Attivo | Abilita l'uso del provider. |
| Default scopes | `openid profile email` | Richiede l'identità e gli attributi di profilo ed email. |
| Trust Email | Disattivato | Il broker non considera automaticamente verificata l'email per effetto di questa opzione. |
| Store Tokens | Disattivato | Keycloak non conserva i token esterni nel collegamento federato per riutilizzarli in seguito. |

Il realm conserva la configurazione nelle tabelle `IDENTITY_PROVIDER` e `IDENTITY_PROVIDER_CONFIG`. Questo spiega perché nel progetto Spring si trova la registrazione OIDC di Keycloak anche quando sullo schermo compare il pulsante Google.

### 6.8 Sequenza di autenticazione con Authorization Code Flow

1. **Avvio nella biglietteria.** Il pulsante di [index.html](src/main/resources/templates/index.html) richiama `/oauth2/authorization/keycloak`. Spring Security avvia una richiesta di autorizzazione verso il realm e conserva il contesto della richiesta in attesa del ritorno.
2. **Scelta di Google.** L'utente seleziona Google sulla pagina di Keycloak. Il broker avvia una seconda richiesta di autorizzazione, con il client ID registrato su Google Cloud, il callback del broker e il proprio `state`.
3. **Ritorno a Keycloak.** Google autentica l'utente e, se necessario, richiede il consenso. Il browser torna al broker con un primo codice, qui chiamato `G`. Keycloak deve correlare la risposta alla richiesta che ha avviato.
4. **Scambio con Google.** Keycloak invia `G` all'endpoint HTTPS dei token di Google autenticandosi con le credenziali del client web. Il broker acquisisce l'identità esterna e risolve il collegamento con l'account del realm.
5. **Ritorno alla biglietteria.** Keycloak riprende la richiesta del punto 1 ed emette un secondo codice, `K`, destinato a Spring. Il browser lo consegna a `/login/oauth2/code/keycloak` con lo `state` della richiesta iniziale.
6. **Sessione applicativa.** Spring scambia `K` con Keycloak usando le proprie credenziali, carica l'utente OIDC e crea il contesto di sicurezza della sessione.

I due codici hanno emittenti e destinatari differenti. Anche la verifica di `state` va eseguita separatamente per ciascuna coppia richiesta-risposta. I DevTools mostrano i reindirizzamenti del browser. Gli scambi dei codici con i token avvengono direttamente tra i server.

In [application-dev.yml](src/main/resources/application-dev.yml) la richiesta di autorizzazione usa HTTPS su `localhost`, mentre Spring contatta gli endpoint token, chiavi pubbliche e UserInfo tramite `http://keycloak:8080`. La rete interna Docker del laboratorio lascia quindi questi tratti privi di cifratura TLS.

### 6.9 Primo accesso e collegamento dell'account

Al primo accesso Google, Keycloak cerca un collegamento tra l'identità esterna e un utente del realm. Se manca, il flusso *First Broker Login* governa la creazione di un account o la verifica necessaria per collegarne uno esistente. La sola coincidenza dell'email non dimostra il possesso dell'account preesistente. Occorre verificare nel realm quali passaggi di conferma siano effettivamente abilitati.

La lettura di `FEDERATED_IDENTITY` ha rilevato due collegamenti Google. Ai successivi accessi il broker può usare il collegamento per ritrovare lo stesso utente, anche con *Store Tokens* disattivato. A rimanere memorizzata è l'associazione tra le identità.

Questo ha una conseguenza concreta sugli acquisti. In [AcquistoController.java](src/main/java/com/teatro/sicuro/biglietteria/controller/AcquistoController.java) la conferma dell'ordine usa `principal.getName()` come identificativo e crea l'utente applicativo se manca. La consultazione dello storico utilizza la stessa chiave. Due modalità di accesso conducono quindi allo stesso storico quando risolvono lo stesso soggetto Keycloak.

### 6.10 Autorizzazione UMA per identificativo di risorsa

Per ogni richiesta protetta, Spring chiede a Keycloak **quale risorsa corrisponde all’URI** e poi **se l’utente può accedere a quella risorsa**. La decisione riguarda l’identificativo restituito da Keycloak. Spring non confronta localmente i ruoli dell’utente con un elenco di ruoli ammessi per l’URL.

Dopo le eccezioni pubbliche, la regola `.anyRequest().access(keycloakAuthorizationManager)` in [SecurityConfig.java](src/main/java/com/teatro/sicuro/biglietteria/config/SecurityConfig.java) verifica la presenza di un utente autenticato e del relativo access token. Se manca uno dei due requisiti, nega l’accesso. Altrimenti passa il token e `request.getRequestURI()` a [KeycloakAuthorizationService.canAccess](src/main/java/com/teatro/sicuro/biglietteria/service/KeycloakAuthorizationService.java).

Il percorso completo comprende due fasi logiche e tre chiamate HTTP. Il servizio non conserva in cache il token applicativo, l’ID della risorsa o l’esito della decisione.

| Fase | Chiamata a Keycloak | Risultato utilizzato da Spring |
|---|---|---|
| 1a. Autenticazione dell’applicazione | `getAppToken()` invia una POST all’endpoint token con `grant_type=client_credentials` e le credenziali del client. | Un token del service account per interrogare la Protection API. |
| 1b. Ricerca della risorsa | `discoverResourceId(uri)` usa il token applicativo per la GET a `/authz/protection/resource_set?uri=<URI>&matchingUri=true` nel realm. | Il primo ID restituito. Se la lista è vuota, l’accesso viene negato. |
| 2. Verifica del permesso | `requestAuthorization(userAccessToken, resourceId)` invia una POST all’endpoint token con il **token dell’utente** come Bearer, grant `urn:ietf:params:oauth:grant-type:uma-ticket`, `audience` pari al client ID e `permission` pari all’ID trovato. | Keycloak valuta le policy. Spring interpreta una risposta HTTP 2xx come assenso e nega l’accesso in caso di rifiuto o errore. |

Il token applicativo permette di individuare la risorsa. Il token utente identifica il soggetto per la decisione. Keycloak decide e Spring applica l’esito tramite `AuthorizationDecision`. La richiesta di permesso contiene il solo ID della risorsa, senza uno scope distinto per metodo HTTP. Se più risorse corrispondono allo stesso URI, conta la prima restituita. Questi aspetti vanno considerati nella configurazione delle risorse del realm.

#### Uso dei ruoli dopo il login

In [SecurityConfig.java](src/main/java/com/teatro/sicuro/biglietteria/config/SecurityConfig.java) il servizio `oidcUserService` decodifica l'access token di Keycloak, legge `realm_access.roles` e `resource_access.biglietteria.roles` e aggiunge il prefisso `ROLE_` per costruire le autorizzazioni Spring. Il `DefaultOidcUser` risultante usa per impostazione predefinita il soggetto `sub` come nome.

I ruoli della sessione hanno tre usi applicativi distinti dalla decisione UMA sull’URI.

| Funzione locale | Componente | Comportamento |
|---|---|---|
| Navigazione | `CustomAuthenticationSuccessHandler` | Seleziona la dashboard in base al ruolo prioritario. Anche la successiva richiesta alla dashboard è soggetta al controllo di accesso. |
| Presentazione | Template Thymeleaf | `sec:authorize` regola la visibilità di elementi come i comandi amministrativi. La protezione dell’URL resta necessaria. |
| Prezzo | `AcquistoController` e `AcquistoServiceImpl` | Il controller legge `ROLE_utente_abbonato` dalla sessione anche alla conferma. Il servizio applica il 5% di sconto al singolo biglietto selezionato. |

Un utente base e un abbonato possono quindi essere entrambi autorizzati a confermare un ordine e pagare prezzi diversi. Il diritto allo sconto è una decisione locale basata sul ruolo. Se il ruolo cambia direttamente nel realm, occorre verificare quando la sessione applicativa recepisce la modifica.

### 6.11 Contromisure IriusRisk per il provider esterno

L'esportazione del 20 dicembre introduce sette controlli per *OpenID Connect Provider*, tutti classificati `Recommended` e `Not tested`. La tabella distingue le prove raccolte dalle verifiche ancora aperte. Gli identificativi hanno prefisso `C-OPENID-CONNECT-PROVIDER-`.

| Controllo | Evidenza acquisita | Verifica da completare |
|---|---|---|
| CNT-01 Autenticazione client | Client web registrato e credenziali configurate | Documentare un accesso completo e la gestione del segreto. |
| CNT-02 HTTPS | Callback HTTPS e TLS configurato sul proxy | Verificare certificato e reindirizzamenti effettivi. Considerare separatamente il traffico interno. |
| CNT-03 Client ID | Identificativi coincidenti nelle due configurazioni | Confrontare il valore inviato nel browser. La validazione lato Google è delegata al provider. |
| CNT-04 Revoca | Google documenta un endpoint di revoca | Provare la revoca con un account di laboratorio, distinguendola dal logout locale. |
| CNT-05 CSRF | Il flusso prevede la correlazione tramite `state` | Controllare le due coppie di richieste e il rifiuto di risposte non correlate in laboratorio. |
| CNT-06 Redirect URI | Un solo callback registrato, coincidente con quello previsto | Confrontarlo con `redirect_uri` nella richiesta verso Google. |
| CNT-07 Eventi | Listener `jboss-logging` presente, salvataggio eventi del realm disabilitato | Configurare e verificare raccolta, accesso, protezione e scadenza degli eventi. |

### 6.12 Protocollo di validazione sperimentale

Le evidenze disponibili attestano la configurazione e la presenza di collegamenti federati. Per completare la verifica funzionale si propone la seguente prova ripetibile.

1. Nel realm di laboratorio aprire **Realm settings → Events → User events settings**, attivare **Save events** e selezionare gli eventi di login, errore, broker, scambio codice e logout. Si propongono sette giorni di conservazione per coprire le prove del laboratorio.
2. Con un account di prova avviare il login in una finestra privata, conservando la cronologia della scheda Network. Verificare client ID, callback, HTTPS e corrispondenza di `state` per ciascuna tratta. Ripetere in una sessione indipendente.
3. Eseguire il logout e accedere di nuovo. Verificare che il soggetto del realm e lo storico dell'account di prova rimangano invariati e che una funzione riservata a un ruolo assente resti inaccessibile.
4. Confrontare gli orari delle operazioni con **Events → User events**. Conservare esito e tipo di evento, oscurando identificativi personali, cookie, codici e token. Il broker osserva solo gli eventi che raggiungono Keycloak.

Prima di allegare log alla relazione occorre considerare che `SecurityConfig.java` registra a livello INFO l'intero insieme dei claim del token. Si raccomanda di ridurre i dati registrati e verificare anche la presenza dei parametri dei callback nei log del proxy.

**Riferimenti.** Il modello di fiducia segue la terminologia di [NIST SP 800-63C-4](https://pages.nist.gov/800-63-4/sp800-63c.html). Per la configurazione e il protocollo si rimanda al [manuale di Keycloak](https://www.keycloak.org/docs/latest/server_admin/index.html#_identity_broker), alla [guida Google OpenID Connect](https://developers.google.com/identity/openid-connect/openid-connect) e alla [procedura Google di revoca](https://developers.google.com/identity/protocols/oauth2/web-server#tokenrevoke). Le verifiche locali sono riepilogate nella [scheda delle contromisure](diagrammi_threat_modeling/08_verifica_google_oidc.md).

---

## 7. Possibili Sviluppi Futuri: Integrazione di un Servizio di Pagamento Esterno (PSP)

Allo stato attuale, il sistema *Teatro Sicuro* gestisce la conferma dell'ordine tramite flusso applicativo interno sincrono (`AcquistoController.confermaAcquisto` -> `AcquistoServiceImpl.creaAcquisto`), generando i titoli di accesso e decrementando i posti disponibili in un'unica transazione locale. Tra le possibili evoluzioni architetturali del progetto rientra l'integrazione di un **Payment Service Provider (PSP)** esterno ipotetico (es. Stripe, Nexi o PayPal) per la gestione dei pagamenti elettronici reali.

### 7.1 Impatto sulla Categorizzazione FIPS 199 e sul Threat Model
Secondo lo standard **FIPS 199**, il sistema è attualmente classificato con livello di impatto complessivo **MODERATE** (criterio *high-water mark* sui tre obiettivi di sicurezza: *Confidentiality*, *Integrity* e *Availability*). L'introduzione di un gateway di pagamento esterno modifica il modello delle minacce (*Threat Model*) in maniera differenziata a seconda del pattern di integrazione adottato:

* **Modello raccomandato (*Hosted Checkout / Redirect / Tokenization*):**
  L'applicazione `biglietteria` delega interamente la raccolta e l'elaborazione dei dati della carta di pagamento (PAN, CVV, scadenza) alla pagina ospitata dal PSP esterno, trattando esclusivamente metadati d'ordine (importo, valuta, stato transazione, ID riferimento).
  * **Impatto FIPS 199:** La categorizzazione rimane di norma **`MODERATE`**. In ambito FIPS 199, il livello `HIGH` è riservato a scenari con impatti catastrofici (perdita di vite umane, compromissione di infrastrutture critiche o collasso finanziario sistemico); per una biglietteria che non custodisce dati di carte di credito, la compromissione di integrità e riservatezza delle transazioni resta coerente con un impatto `MODERATE` (riducendo altresì lo scope normativo **PCI-DSS** al profilo minimo *SAQ A*).
* **Modello sconsigliato (*Direct Card Processing*):**
  La raccolta diretta dei numeri di carta da parte del backend Spring Boot o la loro persistenza su PostgreSQL innalzerebbe drasticamente il rischio su *Confidentiality* e *Integrity*, imponendo l'intero perimetro di conformità PCI-DSS (*SAQ D*) e l'adozione di meccanismi avanzati di cifratura, segmentazione e audit di livello superiore.

Pur mantenendo la baseline FIPS 199 **MODERATE**, l'aggiunta di un PSP introduce due variazioni rilevanti nell'analisi dei rischi (es. in IriusRisk):
1. **Nuovo *Information Type* (NIST SP 800-60):** introduzione di dati relativi a transazioni finanziarie e riconciliazione pagamenti, con particolare enfasi sull'obiettivo di **Integrità** (prevenzione della manomissione di importi, sconti e stati d'ordine) e **Non-Ripudio**.
2. **Estensione del *System Boundary*:** comparsa di un attore esterno fuori dal perimetro controllato, con comunicazioni *outbound* verso le API del PSP e *inbound* asincrone (Webhook) che attraversano il perimetro al di fuori della normale sessione utente OIDC/UMA.

### 7.2 Architettura Ipotetica di Integrazione (Flusso Asincrono a Stati)
Per integrare correttamente un PSP esterno senza introdurre vulnerabilità di *business logic* (es. emissione di biglietti senza pagamento effettivo), il flusso sincrono attuale dovrebbe evolvere in una **macchina a stati asincrona** (`PENDING_PAYMENT` → `PAID` / `FAILED` / `EXPIRED`):

```text
┌─────────┐             ┌───────────────────────┐             ┌───────────────────┐
│ Utente  │             │ Spring Boot (Backend) │             │   PSP Esterno     │
└────┬────┘             └───────────┬───────────┘             └─────────┬─────────┘
     │  1. POST /acquisti           │                                   │
     ├─────────────────────────────>│                                   │
     │                              │ 2. Calcolo importo server-side    │
     │                              │    + Stato PENDING_PAYMENT (TTL)  │
     │                              │ 3. Crea Checkout Session (HTTPS)  │
     │                              ├──────────────────────────────────>│
     │  4. Redirect a Hosted Page   │<──────────────────────────────────┤
     │<─────────────────────────────┤                                   │
     │  5. Inserimento dati carta   │                                   │
     ├──────────────────────────────┼──────────────────────────────────>│
     │                              │  6. Webhook POST /webhooks/payment│
     │                              │     (Payload firmato HMAC-SHA256) │
     │                              │<──────────────────────────────────┤
     │                              │ 7. Verifica firma, importo e      │
     │                              │    idempotenza -> Stato PAID      │
     │  8. Redirect a successUrl    │                                   │
     │<─────────────────────────────┼───────────────────────────────────┤
```

Con riferimento all'architettura esistente di *Teatro Sicuro*, i principali punti di intervento sarebbero:

1. **Logica Applicativa (`AcquistoController` e `AcquistoServiceImpl`):**
   * Il totale dell'ordine e l'eventuale sconto abbonato devono essere calcolati **esclusivamente lato server** a partire dal database (`DisponibilitaSettore`), ignorando qualsiasi importo eventualmente trasmesso dal client.
   * Alla creazione dell'ordine, i posti vengono **riservati temporaneamente** in stato `PENDING_PAYMENT` con una scadenza (`expiresAt`, es. 15 minuti); un job schedulato rilascia automaticamente i posti qualora il pagamento non si perfezioni entro il TTL, prevenendo attacchi DoS di esaurimento inventario.
   * La conferma definitiva (`PAID`) e la generazione dei biglietti avvengono **solo alla ricezione del Webhook server-to-server** e in maniera **idempotente** (controllando l'univocità dell'ID transazione del PSP per evitare emissioni duplicate su retry di rete). Il redirect finale del browser verso `successUrl` ha valore esclusivamente informativo per la UI.
2. **Gestione dei Segreti tramite HashiCorp Vault:**
   * Le chiavi API del PSP e il *Webhook Signing Secret* vengono archiviati nel motore KV di Vault (`secret/biglietteria`), già protetto da autenticazione M2M **AppRole** e storage persistente cifrato, senza alcuna esposizione in chiaro nei file di configurazione o nel repository Git.
3. **Configurazione di Spring Security (`SecurityConfig.java`):**
   * Poiché le chiamate Webhook provengono dai server del PSP e sono prive di sessione utente OIDC, di cookie CSRF e di token UMA, l'endpoint dedicato (es. `/webhooks/payment`) richiede un'eccezione mirata rispetto a `CookieCsrfTokenRepository` e `keycloakAuthorizationManager`, compensata dalla **verifica crittografica obbligatoria della firma HMAC** sull'intero payload HTTP e di una finestra temporale anti-replay.
4. **Reverse Proxy e Content Security Policy (`nginx.conf`):**
   * Adottando il pattern di *redirect* completo verso la pagina ospitata dal PSP, la `Content-Security-Policy` restrittiva già configurata su Nginx (`default-src 'self' ...`) può restare sostanzialmente invariata (estendendo eventualmente solo `form-action` se il redirect avviene tramite POST). Qualora si integrassero SDK o iframe embedded del PSP, sarebbe invece necessario aggiornare in whitelist `script-src`, `frame-src` e `connect-src` limitandole al solo dominio ufficiale del provider.

### 7.3 Nuovi Controlli di Sicurezza Richiesti (NIST SP 800-53 v5)
Sebbene il livello FIPS 199 resti `MODERATE`, l'estensione del sistema al flusso di pagamento esterno rende necessario introdurre (o attivare rispetto a precedenti voci N/A) specifici controlli della baseline NIST SP 800-53 v5:

| Area di Intervento | Controlli NIST SP 800-53 v5 | Requisito Applicativo e Architetturale |
| :--- | :--- | :--- |
| **Integrità e Autenticazione Webhook** | **SC-8, SC-13, SI-7, IA-5** | Verifica obbligatoria della firma crittografica (HMAC-SHA256) e del timestamp anti-replay su ogni notifica dal PSP; validazione rigorosa dei certificati TLS 1.2/1.3 anche per le chiamate *outbound*. |
| **Gestione Chiavi e Segreti PSP** | **SC-12, SC-28** | Custodia e rotazione periodica di API Key e Webhook Secret tramite HashiCorp Vault (AppRole), evitando variabili statiche in chiaro. |
| **Integrità della Business Logic e Controllo Accessi** | **SI-10, AC-3** | Calcolo dei prezzi solo lato server; verifica di congruenza tra importo/valuta attesi e quelli notificati dal PSP; gestione idempotente delle transazioni; verifica della titolarità dell'ordine per prevenire IDOR. |
| **Audit Trail delle Transazioni** | **AU-2, AU-3, AU-12** | Registrazione strutturata di tutti gli eventi critici (`PAYMENT_INITIATED`, `WEBHOOK_SIGNATURE_INVALID`, `PAYMENT_CONFIRMED`, `ORDER_EXPIRED`) con `orderId` e `pspTransactionId`, escludendo e mascherando sempre segreti o token dai log. |
| **Protezione Perimetrale e Anti-DoS** | **SC-5, SC-7, SI-2** | Rate limiting dedicato su creazione sessioni di checkout e sull'endpoint webhook; regole di *egress filtering* verso i soli domini del PSP; aggiornamento controllato degli header CSP in Nginx. |
| **Governance Fornitori e Resilienza** | **SA-9, CA-3, SI-17** | Valutazione della conformità PCI-DSS e degli SLA del PSP esterno; adozione di timeout, *circuit breaker* sulle chiamate HTTP verso il gateway e job di riconciliazione/sblocco degli ordini scaduti. |

---

## 8. Conclusioni

L'integrazione tra la modellazione delle minacce formale basata su **NIST SP 800-53 v5** (effettuata tramite IriusRisk) e l'applicazione tecnica dei **CIS Benchmarks** (CIS Docker e CIS Nginx) ha permesso di trasformare l'architettura di *Teatro Sicuro* da una configurazione di sviluppo standard a un ambiente ingegnerizzato secondo criteri di sicurezza industriale.

L'adozione congiunta di:
- presidi applicativi solidi (Spring Data JPA contro SQLi, UMA per il controllo accessi, Keycloak per l'identità);
- blindatura del reverse proxy e dei canali cifrati (PFS, header di sicurezza, anti-Slowloris);
- isolamento e minimo privilegio a livello container (utente non-root, mem_limit, local binding, no-new-privileges);
- gestione robusta dei segreti convalidata sperimentalmente (AppRole con Minimo Privilegio e storage persistente cifrato);

dimostra l'attuazione concreta del principio di **Defense-in-Depth**, in cui la compromissione di un singolo livello non pregiudica l'integrità, la confidenzialità e la disponibilità dell'intero sistema.


