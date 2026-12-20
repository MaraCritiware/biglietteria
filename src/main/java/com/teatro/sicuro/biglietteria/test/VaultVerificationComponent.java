package com.teatro.sicuro.biglietteria.test;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class VaultVerificationComponent implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(VaultVerificationComponent.class);
    private final Environment environment;

    public VaultVerificationComponent(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(String... args) {
        // La presenza delle proprietà non dimostra da quale sorgente provengano.
        boolean database = StringUtils.hasText(environment.getRequiredProperty("spring.datasource.username"))
                && StringUtils.hasText(environment.getRequiredProperty("spring.datasource.password"));
        boolean ldap = StringUtils.hasText(environment.getRequiredProperty("spring.ldap.password"));
        log.info("Credenziali configurate per PostgreSQL={} e LDAP={}", database, ldap);
    }
}
