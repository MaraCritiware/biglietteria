# 02 — Diagramma Infrastruttura e Rete Docker (CIS Hardening)

Questo diagramma riflette esattamente la configurazione dei container definita in [`docker-compose.yml`](../docker-compose.yml) e [`Dockerfile`](../Dockerfile), mettendo in evidenza l'isolamento delle porte, i limiti di memoria, i flag di hardening runtime e i volumi persistenti.

```mermaid
flowchart TB
    EXT(["Traffico Esterno\n(Browser / Internet)"])
    HOST_ADM(["Amministratore Host\n(Loopback 127.0.0.1)"])

    subgraph DOCKER_HOST["Docker Host - Rete Interna Isolata (compose default bridge)"]
        direction TB

        subgraph EDGE["Perimetro / Reverse Proxy"]
            NGINX["nginx_proxy (nginx:alpine)\nPorte: 0.0.0.0:80, 0.0.0.0:443\nmem_limit: 256m | no-new-privileges: true"]
        end

        subgraph RUNTIME["Livello Applicativo e Identita"]
            APP["app_server (JRE 17 Alpine)\nUser: appuser (non-root, CIS 4.1)\nPorta: 127.0.0.1:8080\nmem_limit: 768m | no-new-privileges: true"]
            KC["keycloak (quay.io/keycloak)\nPorta: 127.0.0.1:8081->8080\nmem_limit: 1024m | no-new-privileges: true"]
            VAULT["vault_server (vault:1.15)\nPorta: 127.0.0.1:8200\nmem_limit: 512m | cap_add: IPC_LOCK\nno-new-privileges: true"]
            VINIT["vault_init (vault:latest)\nHealthcheck: /tmp/vault_ready\nmem_limit: 256m | no-new-privileges: true"]
        end

        subgraph DATA["Livello Dati e Directory"]
            DB_APP["db_server (postgres:15-alpine)\nPorta interna: 5432 (non esposta)\nmem_limit: 512m | no-new-privileges: true"]
            DB_KC["keycloak_db (postgres:15-alpine)\nPorta interna: 5432 (non esposta)\nmem_limit: 512m | no-new-privileges: true"]
            LDAP["ldap-server (openldap:1.3.0)\nPorta: 127.0.0.1:389\nmem_limit: 256m | no-new-privileges: true"]
        end

        subgraph ADMIN_GUI["Strumenti Amministrativi"]
            PGADMIN["pgadmin_gui (dpage/pgadmin4)\nPorta: 127.0.0.1:5050->80\nmem_limit: 512m | no-new-privileges: true"]
            PHPLDAP["phpldapadmin (0.9.0)\nPorta: 127.0.0.1:8090->80\nmem_limit: 256m | no-new-privileges: true"]
        end

        subgraph VOLUMES["Volumi Persistenti & Config"]
            V_VAULT[("vault_data (/vault/data)")]
            V_DB[("db_data (/var/lib/postgresql/data)")]
            V_KCDB[("keycloak_db_data")]
            V_LDAP[("ldap_data + ldap_config")]
            V_CERTS[("./nginx/certs & nginx.conf :ro")]
        end
    end

    EXT -- "HTTPS :443 / HTTP :80" --> NGINX
    HOST_ADM -- "127.0.0.1:5050" --> PGADMIN
    HOST_ADM -- "127.0.0.1:8090" --> PHPLDAP
    HOST_ADM -- "127.0.0.1:8200" --> VAULT
    HOST_ADM -- "127.0.0.1:8081" --> KC
    HOST_ADM -- "127.0.0.1:8080" --> APP

    NGINX --> APP
    NGINX --> KC
    NGINX -. "ro" .-> V_CERTS

    APP --> KC
    APP --> VAULT
    APP --> DB_APP
    APP --> LDAP

    VINIT -- "init.sh" --> VAULT
    VAULT --> DB_APP
    VAULT --> V_VAULT

    KC --> DB_KC
    KC --> LDAP

    DB_APP --> V_DB
    DB_KC --> V_KCDB
    LDAP --> V_LDAP

    PGADMIN --> DB_APP
    PHPLDAP --> LDAP
```

---

## Controlli CIS Docker & NIST Associati

| Controllo | Implementazione Osservata |
| :--- | :--- |
| **CIS Docker 4.1 / NIST PS-6** | `app_server` eseguito come utente non privilegiato `appuser` (`Dockerfile`). |
| **CIS Docker 5.25 / NIST CM-6** | Flag `security_opt: [no-new-privileges:true]` applicato a tutti i servizi in `docker-compose.yml`. |
| **CIS Docker 5.10 / NIST SC-6** | Limiti `mem_limit` definiti per ciascun container (`256m` – `1024m`). |
| **CIS Docker 5.13 / NIST SA-10, SC-7** | Porte amministrative (`5050`, `8090`, `8200`, `8081`, `389`, `8080`) legate a `127.0.0.1`; `db_server` e `keycloak_db` privi di port mapping sull'host. |
| **NIST SC-28 / CP-9** | Persistenza cifrata di Vault su volume `vault_data` e gestione segreti tramite file `.env` escluso da Git. |
