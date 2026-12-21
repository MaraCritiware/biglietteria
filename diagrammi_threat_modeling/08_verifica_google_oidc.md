# Federazione Google e contromisure IriusRisk

Verifica del 20 dicembre 2026 sul realm `biglietteria`. Rispetto al CSV dello stesso giorno senza suffisso, l'esportazione `(1).csv` passa da 174 a 181 righe. Le sette aggiunte appartengono a `OpenID Connect Provider`, identificato con Google in base al diagramma 07. Tutte sono `Recommended` e `Not tested`. Gli ID in tabella hanno prefisso `C-OPENID-CONNECT-PROVIDER-CNT-`.

La schermata locale `img_2.png` del 20 dicembre mostra il client web `keycloak-biglietteria` nel progetto `biglietteria-sso`. Il confronto SQL in sola lettura tra ID mostrato e clientId del broker google ha restituito vero.

Il browser passa da Nginx a Keycloak. Keycloak è client di Google e provider per Spring. Le verifiche del client Spring e quelle del broker Google sono distinte.

| ID | Evidenza | Verifica per chiudere il controllo |
|---|---|---|
| 01 | Provider Google attivo, client ID e secret valorizzati. Due collegamenti federati salvati. | Google conferma client web e secret attivo. Verificare un login completo senza esporre il segreto. |
| 02 | Endpoint Google HTTPS. Nginx riceve su 443 e inoltra X-Forwarded-Proto https. | Verificare durante il login che il callback effettivo usi HTTPS. Il tratto interno Nginx–Keycloak usa HTTP, da valutare separatamente. |
| 03 | Il client ID è configurato. La validazione dei client registrati compete a Google. | ID coincidenti. Confrontare anche il client_id inviato durante il login e allegare la documentazione del provider come evidenza del controllo delegato. |
| 04 | Google documenta un endpoint di revoca. Store Tokens è disattivato nel broker. | Documentare la capacità del provider separatamente dal logout locale. Se serve un test, revocare il consenso con un account di prova e verificare il nuovo accesso. |
| 05 | Il diagramma prevede state. I token CSRF dei form Spring coprono un altro passaggio. | Verificare la correlazione di state tra richiesta a Google e callback e il rifiuto di uno state errato in ambiente di test. Non archiviare valori sensibili. |
| 06 | Google mostra un solo URI autorizzato, coincidente con il callback atteso. | Verificare che Keycloak invii effettivamente `https://localhost/realms/biglietteria/broker/google/endpoint`. |
| 07 | Nel realm events_enabled è falso. È presente il listener jboss-logging. La copertura completa degli eventi non è dimostrata. | Verificare login riusciti, errori e scambi di token nei log. Se manca copertura, configurare raccolta e conservazione con scadenza. Distinguere gli eventi visibili al broker da quelli interni a Google. Evitare codici e token nei log, incluse le query dei callback Nginx. |

La lettura del database ha confermato anche Trust Email disattivato e scope `openid profile email`. Nessun test end-to-end eseguito. Nessuna modifica al realm o al CSV. Il diagramma descrive il flusso previsto e da solo non prova l'esito dei test.

Fonti per la verifica del provider e del broker disponibili nella [guida Google OIDC](https://developers.google.com/identity/openid-connect/openid-connect), nella [guida OAuth per applicazioni web](https://developers.google.com/identity/protocols/oauth2/web-server#tokenrevoke) e nel [manuale di Keycloak](https://www.keycloak.org/docs/latest/server_admin/index.html#configuring-auditing-to-track-events).
