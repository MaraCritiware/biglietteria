# Completamento dei controlli nel laboratorio Biglietteria

I numeri rimandano alle righe dell’[analisi NIST](10_riscontro_nist.csv). Procedere per gruppi, salvare configurazione precedente e dati prima delle modifiche, registrare per ogni prova versione, esito atteso, osservato e limiti. Conservare separatamente i segreti. La guida descrive interventi proposti.

## 1. Chiave TLS e tracciamento delle modifiche (155, 57, 133)

1. Verificare chi ha accesso al repository. Se il materiale è stato condiviso, considerare compromessa la chiave presente in Git. Generare una nuova coppia per il laboratorio con SAN localhost, distribuire la CA di prova ai client e sostituire il certificato precedente. Revocare il certificato precedente se emesso da una CA o rimuoverlo dagli archivi di fiducia se autofirmato.
2. Conservare la nuova chiave **fuori dal repository**, leggibile solo dal processo autorizzato. Montare in Compose una directory dedicata tramite `${NGINX_TLS_DIR:?Impostare NGINX_TLS_DIR}:/etc/nginx/certs:ro`. Mantenere i nomi nginx.key e nginx.crt. Registrare solo il percorso locale in .env. Verificare il mount ricreando nginx dopo il cambio.
3. Aggiungere `nginx/certs/*.key` a .gitignore. Per cessare il tracciamento con copia locale usare `git rm --cached -- nginx/certs/nginx.key`. Valutare separatamente le copie storiche e i cloni. Verificare che `git ls-files nginx/certs/nginx.key` sia vuoto. La cronologia precedente conserva la vecchia chiave.
4. Creare .dockerignore nella radice. Il Dockerfile attuale copia soltanto pom.xml e src. Una lista di inclusione minima è riportata sotto. Verificare separatamente che src non includa credenziali.
5. Sul repository remoto impostare privilegi minimi, protezione del ramo principale, revisione e firma dei nuovi commit. Allegare le impostazioni e verificare le firme con `git log --show-signature -1`.

```dockerignore
**
!pom.xml
!src/
!src/**
```

## 2. Client Keycloak, login federato e audit (45, 48, 125, 135, 174, 176, 177, 190, 193)

Nel realm biglietteria salvare le impostazioni correnti. Tenere aperta una sessione amministrativa separata. Provare una modifica alla volta.

1. In Clients → biglietteria → Settings aggiungere il callback esatto `https://localhost/login/oauth2/code/keycloak` e configurare Valid post logout redirect URIs con `https://localhost/`. Eliminare `https://localhost/*` e provare login locale, Google e logout. Se necessario ripristinare la configurazione precedente e verificare base URL e header del proxy. Il callback Google Cloud resta `https://localhost/realms/biglietteria/broker/google/endpoint`.
2. In Client scopes → biglietteria-dedicated → Scope annotare i ruoli effettivamente richiesti. Assegnare i role scope mapping necessari ai profili applicativi e al service account, compreso il permesso necessario per la Protection API (verificare uma_protection). Disattivare Full Scope Allowed. Con Evaluate verificare i claim attesi per ciascun profilo e che non siano inclusi ruoli estranei. Una mappatura limita i ruoli trasmessi e non deve assegnare privilegi amministrativi a tutti.
3. Verificare la ricerca dell’ID risorsa con token applicativo e la decisione UMA con token utente. Provare un accesso consentito e uno negato, una dashboard per profilo e lo sconto di un abbonato. Usare sessioni nuove. Se tutte le richieste falliscono distinguere un errore della Protection API da un diniego della policy.
4. In Realm settings → Events → User events settings attivare Save events. Selezionare login, errori, broker, code-to-token, refresh e logout. Proposta di conservazione per il laboratorio: sette giorni. Per gli eventi amministrativi evitare Include representation. Limitare la consultazione, verificare gli eventi generati e l’eliminazione a scadenza. La riga Google 48 richiede anche evidenze del fornitore.
5. Rimuovere il log completo di jwt.getClaims() in SecurityConfig e i corpi delle risposte di errore in KeycloakAuthorizationService. In nginx.conf, nel blocco http, configurare un access log senza query, cookie, referer o header di autorizzazione. Controllare anche error log e log dei servizi con dati di prova.
6. Verificare la soglia anti-brute-force di 30 rispetto all’obiettivo del laboratorio. Motivare il timeout codice di 60 s o ridurlo dopo test. Documentare l’algoritmo effettivo per gli utenti locali. Per gli utenti Google o LDAP distinguere le responsabilità sulle password.
7. Per la riga 177 documentare una prova di revoca su un account di test. Verificare separatamente logout, possibilità di rinnovo e validità residua del token. Se richiesta revoca esplicita, acquisire i token autorizzati prima della pulizia locale e inviare da Spring una POST autenticata al percorso del realm `/protocol/openid-connect/revoke` per ciascun token interessato. Prevedere timeout, log senza segreti e logout locale anche in caso di errore remoto. La rotazione refresh richiede una prova con rinnovi concorrenti. Per la revoca Google usare una prova separata di rimozione consenso.
8. Per Google (114, 126, 129, 189, 192, 195) seguire la [scheda federazione](08_verifica_google_oidc.md). Usare il risultato del CSV 10 come stato aggiornato. Confrontare state separatamente sui due percorsi OIDC.

```nginx
log_format laboratorio '$time_iso8601 $request_method $uri $status';
access_log /dev/stdout laboratorio;
```

## 3. Docker e isolamento (nove famiglie CNT)

L’[overlay facoltativo](11_reti_laboratorio.yml) si usa **insieme** al Compose originale. Restringe le adiacenze su rete Docker a 12 coppie per 10 servizi, assegna quote CPU e PID iniziali e conserva i limiti RAM. Non crea regole direzionali, non rimuove le porte sull’host e non impedisce ogni percorso via host. Preserva l’uscita di Keycloak verso Google. Il legame Spring–LDAP è mantenuto per compatibilità e va rimosso se inutilizzato. Le reti dedicate aumentano il numero di subnet necessarie. Controllarne la disponibilità sull’host.

Dalla radice del progetto validare la configurazione. Prima dell’attivazione verificare backup, chiavi di ripristino Vault, disponibilità delle immagini e possibilità di interrompere il laboratorio. Il servizio vault_init esegue nuovamente lo script di bootstrap al riavvio. Verificarne gli effetti sull’AppRole e sui dati KV. Evitare di avviare contemporaneamente due copie sui medesimi volumi.

```bash
docker compose -f docker-compose.yml -f diagrammi_threat_modeling/11_reti_laboratorio.yml config --quiet
# Attivazione in una finestra di manutenzione
docker compose -f docker-compose.yml -f diagrammi_threat_modeling/11_reti_laboratorio.yml up -d
docker compose -f docker-compose.yml -f diagrammi_threat_modeling/11_reti_laboratorio.yml ps
docker stats --no-stream
```

Controllare l’avvio di Vault, le credenziali dinamiche, accesso DB, Google, LDAP, UMA, ordine e logout. Verificare via docker inspect che Nginx non condivida reti con i DB e che keycloak_db condivida una rete solo con Keycloak. Monitorare CPU, memoria e PID anche durante avvio e richieste concorrenti. Se necessario tornare alla topologia iniziale con `docker compose -f docker-compose.yml up -d` e verificare nuovamente le reti. Il ripristino della topologia non annulla scritture dei servizi. Non eliminare volumi. Mantenere entrambi i file in ogni successiva invocazione di up se si conserva l’overlay.

- CNT-01/02/06. Provare prima app_server con read_only attivo, tmpfs su /tmp e cap_drop ALL. Testare startup JVM e scritture necessarie. Estendere per servizio dopo aver identificato directory dati, PID, cache e capability indispensabili. Mantenere volumi dati e no-new-privileges. Documentare eccezioni per i processi di bootstrap.
- CNT-03/09. L’overlay copre CPU, PID e reti. Completare con ulimit, monitoraggio, eccezioni e verifica delle porte pubblicate. Rimuovere le pubblicazioni di debug inutili solo dopo aver verificato accesso amministrativo e callback.
- CNT-04/05. Conservare i bind in sola lettura ove possibile. Separare le chiavi di sblocco da vault_init e restringere l’accesso. Pianificare lo sblocco prima di cambiare il mount. Evitare segreti in immagini, output CI e file versionati.
- CNT-07/08 e righe 100–101. Fissare tag e digest dopo test, scansionare le immagini in CI, conservare report e aggiornare periodicamente. Verificare firma e identità del produttore con uno strumento supportato dal registro. Bloccare immagini non ammesse. Il digest da solo non prova il produttore. Documentare l’eventuale equivalenza rispetto alla richiesta specifica Docker Content Trust.

## 4. Dati e cifratura (39, 46, 50, 61–63, 82, 121–124)

- Prima delle migrazioni creare backup cifrati separati dei due database, ruoli e configurazioni, directory LDAP e storage Vault secondo il rispettivo backend. Proteggere separatamente chiavi e backup. Ripristinare in ambiente isolato e verificare conteggi e funzionalità con dati sintetici. Registrare tempo di ripristino e perdita massima tollerata.
- Preparare una CA di laboratorio e certificati distinti con SAN corrispondenti ai nomi DNS effettivi. Verificare la compatibilità dei nomi con underscore con i client TLS. Preferire alias DNS come db-server, vault-server e keycloak-db sulle reti interessate, aggiornando i client. Distribuire prima la CA, poi attivare TLS sui server, migrare i client e infine rifiutare i collegamenti in chiaro. Ripetere per un servizio alla volta.
- PostgreSQL. Impostare ssl=on con certificato e chiave protetta. Migrare JDBC, pgAdmin, Keycloak e la connessione del database engine Vault in vault/init.sh alla verifica completa del certificato e del nome host. Limitare pg_hba.conf a reti, ruoli e database richiesti con hostssl e scram-sha-256. Esaminare in ordine le regole trust prima di restringerle. Verificare le sessioni con pg_stat_ssl. Per la cifratura a riposo verificare il volume host sottostante. Separare account di servizio dagli accessi amministrativi umani con MFA sul punto di accesso amministrativo.
- Audit PostgreSQL. Attivare log_connections e log_disconnections. Valutare pgAudit compatibile con PostgreSQL 15 per DDL e ruoli in ambiente di prova. Evitare di registrare istruzioni contenenti credenziali dinamiche. Definire accesso, rotazione e retention. Configurare limiti per ruolo e timeout coerenti con il pool JDBC.
- Vault. In vault/config/vault.hcl impostare tls_disable=0, tls_cert_file e tls_key_file. Aggiornare VAULT_ADDR e VAULT_CACERT per CLI e bootstrap, lo schema HTTPS e la fiducia nella CA in Spring Cloud Vault. Includere il nome usato dal controllo locale nel certificato. Verificare login AppRole, lettura KV e rinnovo delle credenziali PostgreSQL. Per la swap preferire una VM di laboratorio dedicata con impostazioni documentate. Non modificare la swap dell’intero PC come effetto collaterale.
- LDAP. Configurare LDAPS o StartTLS con validazione CA sui client Keycloak, Spring e phpLDAPadmin. Aggiornare anche il valore LDAP in Vault. Verificare la versione TLS negoziata rispetto al vincolo ASVS, la policy di blocco della directory e la protezione degli account di prova.
- Keycloak. Preparare HTTPS interno, aggiornare proxy_pass e verifica del certificato upstream in Nginx, endpoint interni in application-dev.yml, JWK in SecurityConfig e URL amministrativo in Vault. Verificare anche la configurazione già persistita. Conservare l’issuer pubblico coerente. Pianificare il passaggio da start-dev alla modalità di produzione prima di un’esposizione reale.

## 5. Build e prove applicative

Nel plugin dependency-check-maven già dichiarato in pom.xml inserire la seguente esecuzione dopo aver verificato una versione supportata. Aggiornare il plugin 9.0.9 e configurare le credenziali NVD tramite segreti della CI. Rimuovere lo skipTests fisso di Surefire e predisporre un profilo test isolato da Vault e database reali.

```xml
<executions>
  <execution>
    <id>analisi-dipendenze</id>
    <phase>verify</phase>
    <goals><goal>check</goal></goals>
  </execution>
</executions>
```

La pipeline deve eseguire `mvn -B verify` e archiviare il report prima di pubblicare l’immagine. Il Dockerfile attuale si ferma a package e salta i test. Provare un POST autorizzato con e senza token CSRF, la rotazione della sessione dopo login, i permessi di due utenti dello stesso ruolo e il rifiuto di quantità non positive lato server. Uniformare gli header duplicati Nginx/Spring. Per la CSP sostituire progressivamente script inline con file locali o nonce, verificando carrello e pagine Keycloak. Motivare le voci Actuator assente e credenziali locali Spring in un’applicazione OIDC.

## 6. Chiusura in IriusRisk

Per ciascuna riga conservare ID, componente, configurazione, data, prova, risultato ed eventuale eccezione. Valutare separatamente le sei istanze Docker. Documentare come ereditati o da verificare i controlli esterni Google, browser, host e repository quando manca evidenza diretta. Non assegnare Passed basandosi sulla sola esistenza del file di configurazione. Ripetere il conteggio dopo le prove.

Riferimenti tecnici per [servizi Compose](https://docs.docker.com/reference/compose-file/services/), [reti](https://docs.docker.com/reference/compose-file/networks/), [firma immagini](https://docs.docker.com/engine/security/trust/), [Keycloak](https://www.keycloak.org/docs/latest/server_admin/index.html), [Vault](https://developer.hashicorp.com/vault/docs/configuration/listener/tcp), [PostgreSQL](https://www.postgresql.org/docs/15/ssl-tcp.html) e [OWASP Dependency-Check](https://dependency-check.github.io/DependencyCheck/dependency-check-maven/).
