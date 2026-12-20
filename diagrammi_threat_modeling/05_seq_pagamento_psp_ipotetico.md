# 05 — Sequence Diagram: Sviluppo Futuro — Pagamento Esterno con PSP (Ipotetico)

Questo diagramma modella l'estensione futura descritta nel Capitolo 6 di [`TESINA_CIS_BENCHMARK.md`](../TESINA_CIS_BENCHMARK.md): la trasformazione del flusso di acquisto sincrono attuale (`AcquistoController.confermaAcquisto`) in una **macchina a stati asincrona** con **Hosted Checkout** e **Webhook firmato**, mantenendo invariata la categorizzazione **FIPS 199 MODERATE**.

```mermaid
sequenceDiagram
    autonumber
    actor U as Utente (Browser)
    participant N as Nginx (:443)
    participant SB as Spring Boot (AcquistoService)
    participant V as Vault (AppRole)
    participant DB as PostgreSQL
    participant PSP as PSP Esterno (Hosted Gateway)

    U->>N: POST /acquisti (Carrello + Token CSRF + Sessione OIDC)
    N->>SB: Forward richiesta autenticata (Keycloak UMA OK)

    SB->>DB: Legge prezzi reali da DisponibilitaSettore
    SB->>SB: Calcola totale e sconto abbonato SOLO server-side
    SB->>DB: Crea Acquisto in stato PENDING_PAYMENT (expiresAt = now + 15m)\ne riserva temporaneamente i posti

    SB->>V: Legge API Key PSP (secret/data/biglietteria)
    V-->>SB: PSP API Key
    SB->>PSP: HTTPS POST /checkout/sessions (orderId, importo, valuta, successUrl, cancelUrl)
    PSP-->>SB: sessionId + checkoutUrl
    SB-->>U: 302 Redirect verso checkoutUrl (pagina ospitata dal PSP)

    Note over U,PSP: I dati della carta (PAN/CVV) NON toccano mai Teatro Sicuro (Scope PCI-DSS SAQ A)
    U->>PSP: Inserisce dati carta e autorizza pagamento (3DS)

    par Notifica asincrona autorevole (Server-to-Server)
        PSP->>N: HTTPS POST /webhooks/payment (payload + Signature HMAC-SHA256 + Timestamp)
        N->>SB: Forward webhook (escluso da CSRF/OIDC, rate-limited)
        SB->>V: Recupera Webhook Signing Secret
        SB->>SB: Verifica firma HMAC-SHA256, finestra anti-replay,\nimporto/valuta e idempotenza (pspTransactionId)
        alt Firma valida e pagamento riuscito
            SB->>DB: Transizione PENDING_PAYMENT -> PAID\ne generazione definitiva Biglietto + QR Code
            SB-->>PSP: 200 OK
        else Firma non valida o importo non congruente
            SB->>SB: Log evento sicurezza (AU-2/AU-12)
            SB-->>PSP: 400/401 Rejected
        end
    and Ritorno visuale dell'utente
        PSP-->>U: Redirect verso https://localhost/acquisti/miei?esito=attesa
        U->>N: GET /acquisti/miei
        N->>SB: Mostra stato ordine aggiornato dal DB
    end

    Note over SB,DB: Job schedulato anti-DoS esaurimento posti
    loop Ogni N minuti
        SB->>DB: Cerca ordini PENDING_PAYMENT con expiresAt < now
        SB->>DB: Stato -> EXPIRED e rilascia posti a DisponibilitaSettore
    end
```

---

## Controlli di Sicurezza Evidenziati dal Sequence Diagram

1. **Mai fidarsi del redirect di ritorno del browser (step 15):** lo stato `PAID` viene applicato esclusivamente al ricevimento del **Webhook firmato** (step 9–12).
2. **Calcolo importi server-side & controllo congruenza (step 4, 11):** impedisce la manipolazione del prezzo lato client (*Business Logic Tampering*, NIST `SI-10`).
3. **Idempotenza su `pspTransactionId` (step 11):** protegge da doppia emissione di biglietti in caso di retry multipli del webhook da parte del PSP.
4. **Rilascio automatico posti scaduti (step 17–18):** mitiga attacchi DoS applicativi volti a bloccare l'inventario del teatro aprendo carrelli mai pagati (`SC-5`).
