# 06 — Classificazione dei Dati e Categorizzazione FIPS 199 (In luogo dell'ERD)

Nel *Threat Modeling* non è necessario disegnare un Entity-Relationship Diagram completo: ciò che serve per giustificare i controlli **NIST SP 800-53 v5** e la baseline **FIPS 199** è la mappatura dei **Tipi di Informazione (*Information Types*)** trattati dal sistema e del relativo livello di impatto (*Confidentiality*, *Integrity*, *Availability*).

```mermaid
flowchart LR
    subgraph FIPS["Categorizzazione Sistema Teatro Sicuro — FIPS 199: MODERATE"]
        direction TB
        D1["1. Identita Utenti e Ruoli\n(Keycloak + OpenLDAP + tabella utenti)\nC: Moderate | I: Moderate | A: Moderate"]
        D2["2. Ordini e Biglietti\n(tabelle acquisti, biglietti, qr_code, prezzi)\nC: Moderate | I: Moderate | A: Moderate"]
        D3["3. Catalogo Spettacoli e Repliche\n(spettacoli, repliche, settori, disponibilita)\nC: Low | I: Moderate | A: Moderate"]
        D4["4. Segreti Infrastrutturali\n(Vault KV, Credenziali DB JIT, Chiavi TLS)\nC: Moderate | I: Moderate | A: Moderate"]
        D5["5. Metadati Pagamento PSP (Futuro)\n(orderId, pspTransactionId, stato, importo)\nNO PAN / NO CVV\nC: Moderate | I: Moderate | A: Moderate"]
    end
```

---

## Matrice degli Information Types (FIPS 199 / NIST SP 800-60)

| Tipo di Informazione | Dove Risiede | Confidentiality | Integrity | Availability | Controlli Principali Applicati |
| :--- | :--- | :---: | :---: | :---: | :--- |
| **Identità e Credenziali Utente** (`username`, `email`, password hash) | Keycloak (`keycloak_db`), `ldap-server`, tabella `utenti` (`id`, `username`, `email`) | **Moderate** | **Moderate** | **Moderate** | Hashing PBKDF2-SHA256 e Brute Force Detection su Keycloak (`IA-5`), OIDC + UMA (`AC-3`), session cookie `HttpOnly/Secure` (`SC-28`). |
| **Transazioni Biglietteria** (`Acquisto`, `Biglietto`, `prezzo_pagato`, `qr_code`) | PostgreSQL (`db_server` - `biglietteria_db`) | **Moderate** | **Moderate** | **Moderate** | Query parametrizzate JPA/Hibernate (`SI-10`), calcolo prezzi lato server, protezione CSRF (`SI-2`), accesso filtrato per proprietario/ruolo (`AC-3`, `AC-6`). |
| **Catalogo Eventi e Disponibilità Posti** (`spettacoli`, `repliche`, `settori`) | PostgreSQL (`db_server`) | **Low** | **Moderate** | **Moderate** | Integrità referenziale SQL, validazione input (`SI-10`), rate limiting Nginx (`SC-5`). |
| **Segreti Applicativi e Credenziali DB** | HashiCorp Vault (`vault_data` cifrato su disco) | **Moderate** | **Moderate** | **Moderate** | Shamir Unseal, AppRole M2M least privilege, credenziali DB effimere JIT a 12h (`SC-12`, `SC-28`, `AC-6`), file `.env` fuori da Git (`SA-10`). |
| **Metadati Pagamento Esterno *(Sviluppo Futuro)*** | PostgreSQL (`orderId`, stato, `pspTransactionId`) + PSP esterno | **Moderate** | **Moderate** | **Moderate** | Delega PAN/CVV a Hosted Checkout (*PCI-DSS SAQ A*), verifica firma HMAC-SHA256 su webhook (`SC-8`, `SI-7`), idempotenza e audit log (`AU-2`, `AU-12`). |

> **Nota sul risultato FIPS 199 (`High-Water Mark`):** poiché nessun tipo di dato applicativo comporta impatti catastrofici di livello `HIGH` (e anche nell'estensione futura con PSP esterno i dati delle carte restano fuori dal perimetro applicativo), la categorizzazione complessiva del sistema resta **`MODERATE`**.
