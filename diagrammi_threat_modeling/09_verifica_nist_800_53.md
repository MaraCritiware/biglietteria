# Verifica delle contromisure IriusRisk e della baseline NIST

**20 dicembre 2026 · Laboratorio Biglietteria.** Confronto in sola lettura tra [diagramma](img.png), [esportazione Excel](countermeasures_biglietteria-1777801179737_2026-12-20.xlsx), CSV precedente con suffisso (1), sorgenti locali incluse modifiche non committate, Git, configurazione dei servizi attivi e schermata Google Cloud. Le righe indicate sono quelle di Excel, intestazione inclusa. L'unico foglio contiene contromisure. Mancano ID delle minacce, rischio inerente e residuo e relazioni minaccia-contromisura. La copertura delle singole minacce rimane da verificare.

## Risultati

| Etichetta dell'esportazione | Required | Recommended | Implemented | N/A | Totale |
|---|---:|---:|---:|---:|---:|
| NIST 800-53 v5 | 73 | 4 | 29 | 9 | 115 |
| ASVS | 1 | 0 | 2 | 0 | 3 |
| Nessuna | 10 | 66 | 0 | 0 | 76 |
| Totale | 84 | 70 | 31 | 9 | 194 |

Tutte le 194 righe riportano Not tested. Rispetto alle 181 precedenti compaiono 13 raccomandazioni Google senza mapping NIST. Per Google le righe 48, 114 e 192 passano da Recommended a Implemented. Il confronto usa componente e Reference ID normalizzando il nome del provider Google. Per Docker i nove ID ricorrono sei volte ciascuno, senza identificatore del container nella tabella. Le 73 righe Required NIST corrispondono a 28 coppie distinte componente-ID. Conservare le ripetizioni e assegnare nomi univoci nel modello prima di chiuderle.

La [matrice completa](09_matrice_iriusrisk.csv) conserva lo stato originale e separa l'evidenza locale dal test. Le raccomandazioni prive di mapping rimangono da esaminare per finalità e responsabilità. Nessuna prova funzionale di login, revoca o ripristino è stata eseguita.

## Ordine di intervento proposto

1. **Chiave TLS e Git, riga 155.** La chiave privata tracciata in `nginx/certs/nginx.key` corrisponde al certificato configurato. Sostituire la coppia, rimuovere la chiave dal tracciamento, escluderla dai futuri commit e verificare eventuali copie condivise. La sola esclusione futura lascia la versione storica. Seguire la [guida GitHub](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository).
2. **Redirect Keycloak, riga 193.** Riaprire la valutazione Implemented. Il client Spring ha `https://localhost/*`. Provare in laboratorio la restrizione a `https://localhost/login/oauth2/code/keycloak` configurando a parte il ritorno post-logout alla home. Il callback Google della riga 195 è già specifico e va preservato.
3. **Rete e cifratura, righe 61–63, 174, 178–183.** PostgreSQL applicativo con ssl off, Vault con tls_disable=1, Keycloak verso LDAP senza StartTLS su ldap e Spring verso Keycloak in HTTP. Dieci servizi nella rete biglietteria_default. Attuare separazione e TLS oppure documentare eccezioni temporanee, ambito e rischio residuo. La riga 63 è ASVS.
4. **Audit e dati nei log, righe 46 e 48.** PostgreSQL applicativo senza pgAudit e con log_statement=none, log_connections e log_disconnections off. Definire registrazione selettiva e retention. Keycloak ha events_enabled e admin_events_enabled falsi. Verificare anche i listener. La riga 48 riguarda Google e richiede evidenza del fornitore. Il solo audit del broker non la chiude. Ridurre i claim registrati a INFO da SecurityConfig e controllare query dei callback nei log Nginx.
5. **Integrità e continuità.** Documentare backup cifrati con ripristino (124), controlli sulle immagini (64–75), firme Git (133), privilegi remoti (57) e gestione della swap (39). Su host è attiva la swap e Vault ha disable_mlock=true. Evitare modifiche globali alla macchina di laboratorio senza valutarne l'impatto.

## Evidenze da valorizzare o rettificare

- **32, 47, 153, 154.** CORS, repository CSRF e tracciamento Git di Compose e Nginx sono presenti. Allegare configurazione e verifiche. Le modifiche Spring locali devono essere incluse nell'immagine provata.
- **132.** Il plugin OWASP è dichiarato senza esecuzione associata al ciclo Maven. Il Dockerfile usa package e salta i test. Collegare check a verify, eseguire verify nella pipeline e conservare il report.
- **Docker.** Limiti RAM e no-new-privileges osservati su tutti i servizi. Mancano quote CPU e PID esplicite. Il processo Vault ha UID 100, il wrapper PID 1 ha UID 0. Evitare conclusioni uniformi per tutte le immagini.
- **Keycloak.** Protezione brute force attiva, soglia 30, codice 60 s e access token 300 s. La rotazione refresh non è attiva. La revoca esplicita al logout non compare in Spring. Per la riga 177 documentare la procedura di revoca e provarne gli effetti. Il realm usa i valori predefiniti per l'algoritmo password e non risultano password locali nel realm verificato. La riga 190 su PBKDF2 resta senza prova.
- **Autorizzazione.** Le righe 11, 13, 170 e 172 senza mapping hanno elementi a supporto in SecurityConfig e KeycloakAuthorizationService. Provare anche l'isolamento tra utenti dello stesso ruolo. Per Google restano Recommended le righe 126, 129, 189, 195. ID e callback trovano riscontro nella configurazione, la revoca e la correlazione state richiedono prove.

## Correzioni al diagramma

In img.png la DMZ e la sottorete privata rappresentano una separazione logica. Identificare lo stato attuale e quello progettato. Distinguere db_server e keycloak_db, aggiungere vault_init, pgAdmin e phpLDAPadmin oppure motivarne l'esclusione. Esplicitare Nginx verso Keycloak per /realms/, Keycloak verso LDAP e il proprio DB, e i due versi del flusso Google. Verificare se il collegamento Spring–LDAP rappresenti uso effettivo o sola configurazione. Rinominare i sei container omonimi. Riesportare le minacce con ID, componente, rischio, stato e contromisure correlate.

## Limiti del confronto NIST

Il [confronto Moderate](09_baseline_moderate.csv) usa la colonna G del secondo foglio del [file locale](../src/main/resources/sp800-53b-control-baselines.xlsx), selezionando le righe con x e confrontando gli ID esatti, incluse le estensioni. Dei 36 identificativi NIST distinti dell'export, 29 compaiono tra le 287 voci Moderate. Le 258 voci senza riferimento esplicito richiedono analisi di applicabilità e di eventuali controlli ereditati. Il conteggio misura i riferimenti e non il grado di conformità. Moderate è l'ipotesi della tesina. La [SP 800-53B](https://csrc.nist.gov/pubs/sp/800/53/b/upd1/final) disciplina selezione e adattamento delle baseline.

Verificare manualmente gli abbinamenti generati con il [catalogo SP 800-53 Rev. 5](https://csrc.nist.gov/pubs/sp/800/53/r5/upd1/final). Ad esempio, PS-6 riguarda accordi di accesso, AC-9 la notifica dell'accesso precedente e CM-8 l'inventario dei componenti. Il minimo privilegio nel Dockerfile, il segreto Google e il tracciamento Git, rispettivamente, non dimostrano da soli questi tre controlli.
