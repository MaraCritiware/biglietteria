package com.teatro.sicuro.biglietteria.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.util.UUID;

/** Registra l'esito del servizio, prima che il controller lo traduca in un redirect. */
final class PrivilegedAudit {
    enum Action { CREA_SPETTACOLO, AGGIUNGI_REPLICA, AGGIUNGI_BIGLIETTO, ATTIVA_ABBONAMENTO, REVOCA_ABBONAMENTO }

    private static final Logger LOG = LoggerFactory.getLogger(PrivilegedAudit.class);

    private PrivilegedAudit() {}

    static void run(Action action, Runnable operation) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = "non_disponibile";
        if (auth != null && auth.getPrincipal() instanceof OidcUser principal) {
            try {
                // Il subject di Keycloak è un UUID. Non registrare email o nomi alternativi.
                actor = UUID.fromString(principal.getSubject()).toString();
            } catch (IllegalArgumentException | NullPointerException ignored) {
                // Una claim in formato diverso non deve bloccare la registrazione dell'esito.
            }
        }
        boolean completed = false;
        try {
            operation.run();
            completed = true;
        } finally {
            LOG.info("audit_privilegi azione={} soggetto={} esito={}",
                    action, actor, completed ? "OK" : "ERRORE");
        }
    }
}
