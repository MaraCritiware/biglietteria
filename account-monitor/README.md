# Monitor accessi · Teatro Sicuro

Progetto Compose separato. Non può disabilitare account. Il risultato riguarda i login osservati al client biglietteria, non tutta l’attività di una persona. Una sessione SSO lunga, i rinnovi o l’accesso ad altri servizi non equivalgono a un nuovo LOGIN qui.

## Dimostrazione offline

Dalla cartella account-monitor, con Docker Compose e utente locale 1000, preparare reports con permessi 700. Eseguire `docker compose up --build --exit-code-from demo demo`. Il container senza rete esegue un ciclo e termina con codice 0. I quattro casi sono sintetici. Il file reports/demo/rapporto.csv è separato dagli eventuali dati reali. Eseguire `python3 -B -m unittest` per i test.

## Collegamento futuro, da approvare separatamente

1. Nel realm biglietteria predisporre un client tecnico account-monitor con autenticazione client e service account. Limitare scope e ruoli alle letture richieste di utenti ed eventi. Verificare view-users e view-events di realm-management, senza ruoli di gestione. Verificare che non erediti ruoli applicativi superflui. Non riusare il client della biglietteria.
2. Verificare che i LOGIN siano registrati e che la conservazione superi l’intervallo di raccolta. Predisporre la credenziale in un file locale secret con permessi 600, fuori da Git. Verificare la CA del laboratorio, la rete biglietteria_proxy_sso e il nome TLS keycloak. La rete condivisa non limita il traffico al solo endpoint API.
3. Solo dopo approvazione, dalla directory del monitor, avviare `docker compose --profile live up -d monitor`. Controllare `docker compose logs monitor` e la data di reports/live/rapporto.csv. Per fermarlo usare `docker compose --profile live stop monitor`. Il profilo reale non è stato collaudato. Verificare con un login noto che gli eventi siano visibili anche per Google.
4. La raccolta avviene all’avvio e ogni 24 ore. In caso di errore il monitor riprova dopo un’ora. Il rapporto precedente può essere obsoleto. Controllare sempre data ed errori. Lo stato locale contiene UUID e tempi, senza email o token. Proteggere i file come dati personali. Ogni ciclo sostituisce il rapporto precedente, non crea un archivio di audit permanente.

## Criteri e limiti

Soglia di prova comune di 90 giorni, da approvare per categoria. Un login recente indica ATTIVO. DISABILITATO deriva dal flag di Keycloak. Senza 90 giorni di osservazione e senza login recente, STORICO_INSUFFICIENTE. Una pausa superiore a 48 ore o almeno pari alla conservazione dichiarata azzera la finestra osservata. Non si rilevano tutte le possibili perdite silenziose di eventi. DA_RIESAMINARE richiede verifica umana, anche per account mai usati, prima di ogni decisione. Considerare eccezioni, stagionalità e attività in altre applicazioni.

## Evidenze riutilizzabili per la tesina

Il 21 dicembre 2026 la demo ha prodotto quattro esiti distinti e gli otto test sono passati. AC-2(1) riguarda l’automazione del rapporto, AC-2(3) la successiva gestione degli account da riesaminare. AU-6 e AU-7 possono usare lo stesso CSV per la revisione e il riepilogo. AC-6 richiede di verificare i privilegi del client reale. Il monitor non copre tutte le operazioni amministrative di AC-2(4), né la conservazione integrale degli eventi di AU-11.

## Aggiornamento del 21 dicembre 2026

Il profilo reale è stato avviato e verificato in sola lettura su 13 identità. Per la CA di laboratorio il client usa il profilo TLS standard con verifica della catena e del nome DNS. La [procedura AC-2(3)](DISABILITAZIONE.md) comprende la simulazione separata e il riesame prima della sospensione manuale.
