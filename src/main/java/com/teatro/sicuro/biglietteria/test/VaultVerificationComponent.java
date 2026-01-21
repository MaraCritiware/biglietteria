package com.teatro.sicuro.biglietteria.test;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// CommandLineRunner esegue il codice nel metodo run() subito dopo l'avvio di Spring
@Component
public class VaultVerificationComponent implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(VaultVerificationComponent.class);

    // Iniettiamo i valori di DB e LDAP che Vault dovrebbe fornire
    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Value("${spring.ldap.password}")
    private String ldapManagerPassword;

    @Value("${pippo:NOT_FOUND}")
    private String pippo;

    @Override
    public void run(String... args) throws Exception {
        log.info("--- INIZIO VERIFICA INTEGRAZIONE VAULT ---");

        // Se la connessione a Vault è OK, vedrai 'dev_user'
        log.info("Database Username letto: {}", dbUsername);

        log.info("Database password letto: {}", dbPassword);

        // Non stampiamo la password in chiaro! Controlliamo solo la lunghezza
        // per confermare che non è nulla e che il valore è stato recuperato.
        // Se la password è stata recuperata, la lunghezza dovrebbe essere 23.
        if (ldapManagerPassword != null) {
            log.info("Lunghezza Password LDAP: {} caratteri", ldapManagerPassword.length());
        } else {
            log.error("ATTENZIONE: Password LDAP non recuperata da Vault!");
        }

        log.info("Valore di pippo = {}", pippo);
        log.info("--- FINE VERIFICA INTEGRAZIONE VAULT ---");
    }
}