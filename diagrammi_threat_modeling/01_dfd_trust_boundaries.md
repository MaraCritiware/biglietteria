# 01 — Data Flow Diagram (DFD) e Trust Boundaries

Questo diagramma rappresenta la vista centrale del *Threat Modeling* di **Teatro Sicuro**: identifica le **entità esterne**, i **processi**, i **data store** e soprattutto i **Trust Boundaries** attraversati dai flussi di dati (base per l'analisi STRIDE e per il modello IriusRisk / NIST SP 800-53 v5).

```mermaid
flowchart LR
    subgraph TB_EXT["Trust Boundary 1: Rete Esterna (Untrusted)"]
        USER(["Utente / Operatore\n(Browser Web)"])
        PSP(["PSP Esterno Ipotetico\n(Sviluppo Futuro)"])
    end

    subgraph TB_ADMIN["Trust Boundary 5: Host Locale Amministratore (127.0.0.1)"]
        ADMIN(["Amministratore Locale"])
    end

    subgraph TB_DMZ["Trust Boundary 2: Perimetro Reverse Proxy"]
        NGINX["Nginx Reverse Proxy\n(nginx_proxy :80 -> :443 TLS 1.2/1.3)"]
    end

    subgraph TB_APP["Trust Boundary 3: Rete Interna Docker (Application Tier)"]
        APP["Spring Boot App\n(app_server :8080, appuser)"]
        KC["Keycloak IdP & UMA\n(keycloak :8080)"]
        VAULT["HashiCorp Vault\n(vault_server :8200)"]
        VINIT["Vault Init CLI\n(vault_init)"]
    end

    subgraph TB_DATA["Trust Boundary 4: Data Tier & Storage Persistente"]
        DB_APP[("PostgreSQL App\n(db_server :5432\nbiglietteria_db)")]
        DB_KC[("PostgreSQL Keycloak\n(keycloak_db :5432)")]
        LDAP[("OpenLDAP\n(ldap-server :389\ndc=biglietteria,dc=it)")]
        VOL_VAULT[("Volume Cifrato\nvault_data")]
    end

    subgraph TB_TOOLS["Console Amministrative (Bound solo su 127.0.0.1)"]
        PGADMIN["pgAdmin\n(:5050)"]
        PHPLDAP["phpLDAPadmin\n(:8090)"]
    end

    %% Flussi Esterni -> DMZ
    USER -- "1. HTTPS (TLS 1.2/1.3 + Cookie HttpOnly/Secure + CSRF)" --> NGINX
    PSP -. "2. Webhook HTTPS POST /webhooks/payment\n(Firma HMAC-SHA256 - Futuro)" .-> NGINX

    %% Flussi DMZ -> App Tier
    NGINX -- "3. HTTP Proxy + X-Forwarded-*\n(/, /acquisti, /dashboard)" --> APP
    NGINX -- "4. HTTP Proxy + X-Forwarded-*\n(/realms/, /resources/, /keycloak-admin/)" --> KC

    %% Flussi App Tier interni
    APP -- "5. OIDC Token & UMA Ticket\n(http://keycloak:8080)" --> KC
    APP -- "6. AppRole Login + Lettura KV\n+ DB Creds JIT (HTTP :8200)" --> VAULT
    APP -- "7. LDAP Query/Bind\n(ldap://ldap-server:389)" --> LDAP
    APP -. "8. HTTPS Outbound Create Checkout\n(Futuro PSP)" .-> PSP

    %% Flussi Vault Init & Storage
    VINIT -- "9. Init, Shamir Unseal, Policy,\nAppRole & DB Engine Setup" --> VAULT
    VAULT -- "10. Storage Cifrato a Riposo" --> VOL_VAULT

    %% Flussi verso Data Tier
    APP -- "11. JDBC + Credenziali JIT (TTL 12h)" --> DB_APP
    VAULT -- "12. Provisioning Ruoli Effimeri\n(CREATEROLE)" --> DB_APP
    KC -- "13. JDBC Dati Realm/Utenti" --> DB_KC
    KC -- "14. Federazione Utenti LDAP" --> LDAP

    %% Flussi Admin Localhost
    ADMIN -- "15. HTTP 127.0.0.1:5050" --> PGADMIN
    ADMIN -- "16. HTTP 127.0.0.1:8090" --> PHPLDAP
    ADMIN -- "17. HTTP 127.0.0.1:8200" --> VAULT
    ADMIN -- "18. HTTP 127.0.0.1:8081" --> KC
    PGADMIN -- "19. SQL :5432" --> DB_APP
    PHPLDAP -- "20. LDAP :389" --> LDAP
```

---

## Punti Chiave per l'Analisi STRIDE / NIST

* **Confine 1 -> 2 (Internet -> Nginx):** unico punto di ingresso esposto su `0.0.0.0:80/443`. Protetto da TLS 1.2/1.3 PFS (`SC-8`), rate limiting e timeout anti-Slowloris (`SC-5`), security headers (`CSP`, `HSTS`, `X-Frame-Options`) e restrizione metodi HTTP `GET/POST/HEAD` (`AC-3`).
* **Confine 2 -> 3 (Nginx -> Spring Boot / Keycloak):** traffico isolato nella rete Docker interna con forwarding esplicito degli header `X-Forwarded-Proto` e cookie flags `Secure; SameSite=Lax`.
* **Confine 3 -> 4 (App -> PostgreSQL / Vault / LDAP):** separazione delle identità tramite credenziali dinamiche effimere (TTL 12h) generate da Vault (`AC-6`, `IA-5`) e protezione da SQL Injection tramite JPA/Hibernate (`SI-10`).
* **Confine 5 (Admin Locale):** interfacce di gestione (`pgAdmin`, `phpLDAPadmin`, `Vault UI`, `Keycloak`) non esposte in rete LAN ma vincolate a `127.0.0.1` (`SA-10`, `SC-7`).
