# AC-2(3) · Riesame e sospensione reversibile

La soglia di laboratorio è 90 giorni. L’assenza di login al client biglietteria è un segnale da verificare. Disabilitare nel realm può incidere anche su altri client. Il monitor rimane in sola lettura.

## Prova per l’esame

Dalla cartella account-monitor eseguire `python3 -B review.py demo`. I 121 giorni simulati vengono ricostruiti nello [storico](reports/simulazione/storico.csv). Il file [esiti](reports/simulazione/esiti.csv) riporta i sette casi dopo la revisione. Abilitato vale 1 per gli account abilitati e 0 per quelli disabilitati. Ogni esecuzione sostituisce solo i due CSV simulati. La demo non contatta Keycloak.

## Procedura operativa proposta

1. Ogni settimana l’amministratore esegue dalla cartella account-monitor `docker compose exec -T monitor python -B - verifica <review.py`. Il programma legge lo stato reale e rilegge gli eventi. Se fallisce, lo storico presenta lacune o il rapporto è datato, sospendere le decisioni. Non importare mai i CSV di simulazione.
2. Considerare solo gli UUID indicati come VERIFICA_MANUALE. Escludere account tecnici, di emergenza e privilegiati da questa procedura ordinaria. In caso di storico insufficiente o assenza di login noti, raccogliere altre evidenze. Non dedurre inattività dalla sola data di creazione.
3. Controllare identità, ruoli, accessi periodici o stagionali, sessioni attive, altri client, abbonamenti e stato del rapporto con il teatro. Verificare anche la fonte LDAP e le identità Google collegate. Se l’uso è periodico o vi sono dubbi, mantenere attivo. Avvisare il titolare e richiedere conferma nominativa al responsabile.
4. Subito prima dell’azione ripetere il comando e controllare gli eventi più recenti nella console. Se il candidato non compare più, vi sono nuovi accessi o non è possibile verificare l’identità, annullare la sospensione. La verifica manuale non è atomica rispetto a un nuovo accesso.
5. Solo dopo approvazione individuale, nel realm biglietteria aprire Users, individuare l’UUID esatto, verificare il collegamento LDAP e disattivare Enabled per il singolo utente. Non usare Delete. Prima del primo impiego reale collaudare la propagazione su un utente di laboratorio autorizzato, poiché LDAP è WRITABLE. Verificare separatamente sessioni esistenti, token e accesso federato. Non presumere che la disabilitazione interrompa ogni sessione.
6. Registrare data UTC, UUID, evidenza, motivazione, approvatore, esecutore ed esito in un registro ad accesso limitato. Verificare l’evento amministrativo USER e lo stato alla raccolta successiva. Non includere credenziali o email nella tesina.
7. Per riabilitare, verificare identità e autorizzazione, riesaminare i ruoli, riattivare Enabled sullo stesso UUID e confermare la coerenza LDAP. Registrare la riattivazione e verificarne l’esito.

Questa procedura riguarda l’inattività. Cessazione, compromissione o scadenza contrattuale richiedono un intervento distinto, senza attendere la soglia.
