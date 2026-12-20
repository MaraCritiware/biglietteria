# 04 — Sequence Diagram: Bootstrap Segreti Vault (AppRole) e Rotazione DB JIT

Questo diagramma descrive il ciclo di vita dei segreti e delle credenziali dinamiche del database, basato su [`docker-compose.yml`](../docker-compose.yml), [`bootstrap.yml`](../src/main/resources/bootstrap.yml), [`biglietteria-policy.hcl`](../vault/policies/biglietteria-policy.hcl) e [`VaultSwappingDataSourceConfig.java`](../src/main/java/com/teatro/sicuro/biglietteria/config/VaultSwappingDataSourceConfig.java).

```mermaid
sequenceDiagram
    autonumber
    participant VI as vault_init (CLI)
    participant V as vault_server (:8200, storage file)
    participant SB as Spring Boot (app_server)
    participant SW as VaultSwappingDataSourceConfig
    participant DB as PostgreSQL (db_server :5432)

    Note over VI,V: Fase 0A - Inizializzazione, Shamir Unseal e Policy
    V->>V: Avvio in stato Sealed (dati cifrati su /vault/data)
    VI->>V: vault operator init / unseal (Shamir Keys)
    V-->>VI: Sealed: false
    VI->>V: Configura KV secret/biglietteria (Keycloak, LDAP)
    VI->>V: Applica policy biglietteria-policy (solo READ su secret/data/biglietteria e database/creds/biglietteria-dyn)
    VI->>V: Configura AppRole (role_id + secret_id) e Database Engine (postgres-dyn)
    VI->>VI: Crea /tmp/vault_ready (healthcheck healthy)

    Note over SB,V: Fase 0B - Bootstrap Spring Cloud Vault (bootstrap.yml)
    SB->>V: POST /v1/auth/approle/login (role_id, secret_id da .env)
    V-->>SB: Token client effimero (TTL limitato, policy biglietteria-policy)
    SB->>SB: LifecycleAwareSessionManager pianifica rinnovo automatico token
    SB->>V: GET /v1/secret/data/biglietteria (X-Vault-Token)
    V-->>SB: Segreti statici in memory (keycloak.client-secret, spring.ldap.password)

    Note over SB,DB: Fase 1 - Credenziali Dinamiche JIT & Hot-Swap Pool HikariCP
    SB->>SW: @PostConstruct init() -> swapNow("STARTUP")
    SW->>V: vault.read("database/creds/biglietteria-dyn")
    V->>DB: CREATE ROLE "v-approle-..." VALID UNTIL (now + 12h)\nGRANT SELECT, INSERT, UPDATE, DELETE (no DDL, no CREATEROLE)
    DB-->>V: Ruolo temporaneo creato
    V-->>SW: username + password effimeri + leaseId
    SW->>SW: buildPool(jdbcUrl, username, password) -> HikariDataSource
    SW->>SW: swappable.setDelegate(newPool)

    loop Ogni rotateDelayMs (39.600.000 ms = 11 ore in dev)
        SW->>V: vault.read("database/creds/biglietteria-dyn")
        V->>DB: Crea nuovo ruolo effimero JIT (TTL 12h)
        V-->>SW: Nuove credenziali temporanee
        SW->>SW: buildPool(newPool) -> swappable.setDelegate(newPool)
        SW->>SW: oldPool.close() (nessun downtime applicativo)
    end
```

---

## Benefici di Sicurezza Dimostrati

* **Eliminazione del token `root` applicativo (NIST AC-6 / IA-5):** `app_server` si autentica tramite AppRole ed è confinato alla sola lettura dei due percorsi consentiti da `biglietteria-policy.hcl`.
* **Zero credenziali DB permanenti nell'app:** Spring Boot non conosce mai le credenziali di amministrazione di PostgreSQL; riceve utenti temporanei privi di permessi DDL (`DROP`, `ALTER`, `CREATEROLE`), limitando l'impatto di un'eventuale compromissione applicativa.
* **Continuità operativa senza riavvio:** `SwappableDataSource` sostituisce a caldo il pool HikariCP prima della scadenza del lease (rotazione a 11h su un TTL di 12h).
