# Riscontro tecnico sulle contromisure del 20 dicembre 2026

Il [dettaglio delle 115 righe NIST](10_riscontro_nist.csv) aggiorna la valutazione preliminare 09 con prove locali. Numeri di riga riferiti all'Excel originale. Sono inclusi sorgenti locali, dati delle verifiche 09, JAR attivo, configurazioni e risposte osservate. Nessuna modifica ai servizi o agli stati IriusRisk.

| Stato Excel | Riscontro diretto | Parziale | Lacuna osservata | Da chiarire o delegata | Totale |
|---|---:|---:|---:|---:|---:|
| Required | 10 | 33 | 13 | 17 | 73 |
| Implemented | 8 | 10 | 2 | 9 | 29 |
| Totale | 18 | 43 | 15 | 26 | 102 |

Il denominatore di 102 mantiene per confrontabilità l'unione degli stati Required e Implemented, escludendo 4 Recommended e 9 N/A. La priorità originaria delle righe Implemented è ignota. Riscontro diretto significa evidenza tecnica della misura principale, anche solo configurativa. Non certifica tutti i requisiti procedurali o un test Passed. Parziale indica almeno un elemento attivo con copertura incompleta. Le lacune indicano contraddizioni o assenze concrete. Le voci da chiarire comprendono anche applicabilità e responsabilità di terzi.

Il 17,65% (18/102) ha riscontro diretto. Il 59,80% (61/102) include anche le misure parziali. Tra le sole Required, 10/73 (13,70%) hanno riscontro diretto. Il conteggio misura righe di contromisure a peso uguale, senza esprimere conformità alla baseline o riduzione percentuale del rischio.

## Docker nel diagramma

L'Excel riporta sei occorrenze indistinguibili per ciascuna voce. Sono stati associati collettivamente i sei servizi raffigurati in img.png. PostgreSQL è interpretato come db_server. Non è stato assegnato un ordine arbitrario alle righe. Le evidenze comuni sono state applicate a tutte e sei.

| Servizio | UID osservato | Limite RAM MiB | Bind del progetto |
|---|---|---:|---|
| nginx_proxy | master 0, worker 101 | 256 | configurazione e certificati in sola lettura |
| app_server | Java 100 | 768 | nessuno |
| db_server | postgres 70 | 512 | inizializzazione in sola lettura |
| ldap-server | slapd 999, supervisore 0 | 256 | nessuno |
| keycloak | Java 1000 | 1024 | nessuno |
| vault_server | vault 100, wrapper 0 | 512 | configurazione in sola lettura |

| Docker CNT | Esito sui sei servizi | Evidenza |
|---|---|---|
| 01 | Parziale | AppArmor docker-default e no-new-privileges. Root filesystem scrivibile. |
| 02 | Parziale | Processi applicativi non privilegiati o worker dedicati. Garanzie di build incomplete. |
| 03 | Parziale | RAM limitata. Quote CPU e limite PID espliciti assenti. |
| 04 | Riscontro diretto | Assenti bind di directory di sistema host e socket Docker. I bind di progetto sono in sola lettura. |
| 05 | Parziale | Uso di variabili esterne. Manca .dockerignore. La chiave TLS è tracciata. |
| 06 | Parziale | Nessun privileged, AppArmor e seccomp predefinito sul daemon. Monitoraggio e patch da dimostrare. |
| 07 | Da verificare | Scansione delle immagini e gestione patch da dimostrare. |
| 08 | Da verificare | Firma e verifica obbligatoria delle immagini da dimostrare. |
| 09 | Lacuna | Rete unica biglietteria_default. Il binding locale delle porte non separa i servizi. |

I quattro servizi aggiuntivi keycloak_db, pgadmin, phpldapadmin e vault_init sono esclusi dalle 54 righe. In particolare vault_init ha un bind scrivibile su /vault/keys. I risultati sui sei servizi non si estendono automaticamente ai quattro ausiliari.

## Prove e limiti

Ispezione tramite docker inspect, docker top, nginx -t, lettura delle classi nel JAR, SELECT in transazioni di sola lettura e richieste locali alla home e all'avvio OIDC. Il test di sintassi Nginx segnala text/html duplicato alla riga 77. Il proxy duplica alcuni header e risponde 405 a OPTIONS. Le prove TLS usano il certificato del laboratorio come riferimento di fiducia. Il test CORS riguarda HEAD sulla home. Nessuna prova di login completo, blocco account, revoca, ripristino o validazione delle policy di terzi. Gli esiti tecnici non sostituiscono le verifiche di processo.
