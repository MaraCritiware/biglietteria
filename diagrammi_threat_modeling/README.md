# Diagrammi di Threat Modeling — Teatro Sicuro

Questa cartella raccoglie i diagrammi architetturali, di flusso e di sicurezza del progetto **Teatro Sicuro** (`biglietteria`), costruiti a partire dalla configurazione reale dell'applicazione e allineati alla modellazione **NIST SP 800-53 v5**, **FIPS 199 (Moderate)** e **CIS Benchmarks (Docker & Nginx)**.

---

## Indice dei Diagrammi

| File | Tipo | Scopo nel Threat Modeling |
| :--- | :--- | :--- |
| [01_dfd_trust_boundaries.md](01_dfd_trust_boundaries.md) | **Data Flow Diagram (DFD)** | Vista principale con **Trust Boundaries**, entità esterne, processi, data store e flussi dati (base per analisi STRIDE / IriusRisk). |
| [02_infrastruttura_docker_cis.md](02_infrastruttura_docker_cis.md) | **Diagramma Infrastruttura & Rete Docker** | Topologia dei container in `docker-compose.yml`, binding porte (`0.0.0.0` vs `127.0.0.1`), volumi persistenti e controlli CIS Docker / Nginx. |
| [03_seq_autenticazione_uma.md](03_seq_autenticazione_uma.md) | **Sequence Diagram (OIDC + UMA)** | Flusso completo di autenticazione OAuth2/OIDC e autorizzazione per-risorsa tramite Keycloak UMA (`SecurityConfig` + `KeycloakAuthorizationService`). |
| [04_seq_vault_approle_db_jit.md](04_seq_vault_approle_db_jit.md) | **Sequence Diagram (Vault AppRole & DB JIT)** | Bootstrapping dei segreti KV con AppRole (`bootstrap.yml`) e rotazione automatica delle credenziali PostgreSQL (`VaultSwappingDataSourceConfig`). |
| [05_seq_pagamento_psp_ipotetico.md](05_seq_pagamento_psp_ipotetico.md) | **Sequence Diagram (Sviluppo Futuro PSP)** | Flusso asincrono a stati con gateway di pagamento esterno (Hosted Checkout + Webhook firmato HMAC-SHA256 + idempotenza). |
| [06_classificazione_dati_fips199.md](06_classificazione_dati_fips199.md) | **Classificazione Dati & FIPS 199** | Mappa dei tipi di informazione (*Information Types*) e valutazione C/I/A (`MODERATE`), in sostituzione di un ERD completo. |

I sorgenti Mermaid puri (`.mmd`) sono disponibili anche nella sottocartella [`sorgenti_mmd/`](sorgenti_mmd/) per l'importazione diretta in tool esterni.

---

## Come Visualizzare ed Esportare i Diagrammi

* **In IntelliJ IDEA / VS Code:** aprire direttamente i file `.md` con il plugin Mermaid abilitato per vedere il rendering interattivo.
* **Su GitHub / GitLab:** i blocchi ```` ```mermaid ```` nei file `.md` vengono renderizzati automaticamente.
* **Esportazione PNG / SVG (per la tesina PDF/Word):**
  * Incollare il contenuto di un file `.mmd` su [mermaid.live](https://mermaid.live/) ed esportare in `PNG` o `SVG`.
  * Oppure, se si installa `mermaid-cli`:
    ```bash
    npx @mermaid-js/mermaid-cli -i sorgenti_mmd/01_dfd_trust_boundaries.mmd -o 01_dfd_trust_boundaries.png -b white
    ```
