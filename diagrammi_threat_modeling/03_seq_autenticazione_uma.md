# 03 — Sequence Diagram: Autenticazione OIDC e Autorizzazione UMA (Keycloak)

Questo diagramma descrive il flusso esatto implementato in [`SecurityConfig.java`](../src/main/java/com/teatro/sicuro/biglietteria/config/SecurityConfig.java), [`KeycloakAuthorizationService.java`](../src/main/java/com/teatro/sicuro/biglietteria/service/KeycloakAuthorizationService.java) e [`application-dev.yml`](../src/main/resources/application-dev.yml) per autenticare l'utente via OIDC e validare l'accesso a ogni URI protetta tramite Keycloak UMA.

```mermaid
sequenceDiagram
    autonumber
    actor U as Utente (Browser)
    participant N as Nginx (:443 TLS)
    participant S as Spring Boot (app_server)
    participant K as Keycloak (:8080)
    participant L as OpenLDAP / Keycloak DB

    Note over U,N: Fase 1 - Richiesta risorsa protetta e Login OIDC (Authorization Code)
    U->>N: GET https://localhost/acquisti/miei
    N->>S: Forward HTTP + X-Forwarded-Proto: https
    S->>S: Utente non autenticato -> avvio OAuth2 Login
    S-->>U: 302 Redirect -> https://localhost/realms/biglietteria/protocol/openid-connect/auth

    U->>N: GET /realms/biglietteria/protocol/openid-connect/auth
    N->>K: Proxy HTTP verso keycloak:8080
    K-->>U: Pagina Login Keycloak (via Nginx)
    U->>N: POST credenziali utente
    N->>K: Forward credenziali
    K->>L: Verifica identita e ruoli (PBKDF2 / LDAP)
    L-->>K: Identita valida + ruoli
    K-->>U: 302 Redirect -> /login/oauth2/code/keycloak?code=...

    U->>N: GET /login/oauth2/code/keycloak?code=...
    N->>S: Forward callback OAuth2
    S->>K: POST http://keycloak:8080/.../token (code + client_id + client_secret)
    K-->>S: ID Token + Access Token (JWT)
    S->>S: oidcUserService: estrae ruoli e crea sessione\n(Cookie HttpOnly, Secure, SameSite=Lax)
    S-->>U: 302 Redirect alla risorsa richiesta

    Note over U,K: Fase 2 - Autorizzazione dinamica UMA su ogni richiesta protetta
    U->>N: GET /acquisti/miei (Session Cookie)
    N->>S: Forward richiesta autenticata
    S->>S: keycloakAuthorizationManager estrae Access Token

    S->>K: POST /token (grant_type=client_credentials) [getAppToken]
    K-->>S: Service Account Token

    S->>K: GET /authz/protection/resource_set?uri=/acquisti/miei&matchingUri=true
    K-->>S: resourceId

    S->>K: POST /token (grant_type=uma-ticket, bearer=userAccessToken, permission=resourceId)
    alt Accesso consentito dalle policy UMA
        K-->>S: 200 OK (RPT / Token con permesso)
        S-->>N: 200 OK (Pagina Thymeleaf renderizzata)
        N-->>U: Risposta HTTPS
    else Policy non soddisfatta (401/403)
        K-->>S: 403 access_denied (not_authorized)
        S-->>N: 403 / Redirect -> /access-denied
        N-->>U: Pagina Access Denied
    end
```

---

## Aspetti di Sicurezza Evidenziati

* **Zero cache dei permessi UMA:** `KeycloakAuthorizationService.canAccess(...)` esegue ogni volta discovery della risorsa e verifica del ticket UMA in tempo reale, garantendo che una revoca di ruolo abbia effetto immediato (`AC-3`, `AC-6`).
* **Separazione canali Browser vs Back-channel:** la `authorization-uri` passa su `https://localhost/realms/...` (via Nginx), mentre lo scambio `token-uri`, `jwk-set-uri` e le chiamate UMA avvengono sul canale interno `http://keycloak:8080` senza esporre il `client-secret` al browser.
* **Protezione Sessione e CSRF:** il cookie di sessione ha flag `HttpOnly`, `Secure` e `SameSite=Lax`, mentre le richieste di mutazione stato sono protette da `CookieCsrfTokenRepository.withHttpOnlyFalse()` (`SI-2`, `SC-28`).
