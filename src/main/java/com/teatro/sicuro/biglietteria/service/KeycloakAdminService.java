package com.teatro.sicuro.biglietteria.service;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.representations.idm.RoleRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KeycloakAdminService {

    // 1. Iniezione dei valori di configurazione da Vault/application.yml
    @Value("${keycloak.admin.server-url}")
    private String serverUrl;

    @Value("${keycloak.admin.realm}")
    private String realm;

    @Value("${keycloak.admin.client-id}")
    private String clientId;

    @Value("${keycloak.admin.client-secret}")
    private String clientSecret;

    private Keycloak keycloak;

    // 2. Metodo per inizializzare la connessione a Keycloak
    private Keycloak getKeycloakInstance() {
        if (keycloak == null) {
            keycloak = KeycloakBuilder.builder()
                    .serverUrl(serverUrl)
                    .realm(realm)
                    .grantType("client_credentials") // Autenticazione "da server a server"
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .build();
        }
        return keycloak;
    }

    // 3. Metodo principale per promuovere l'utente
    public void promoteUserToAbbonato(String userId) {
        // Ottiene un'istanza del client di amministrazione
        Keycloak kc = getKeycloakInstance();

        // 4. Cerca i ruoli che ci interessano nel realm di Keycloak
        RoleRepresentation abbonatoRole = kc.realm(realm).roles().get("utente_abbonato").toRepresentation();
        RoleRepresentation standardRole = kc.realm(realm).roles().get("utente_standard").toRepresentation();

        // 5. Assegna il nuovo ruolo "abbonato" all'utente
        kc.realm(realm).users().get(userId).roles().realmLevel().add(List.of(abbonatoRole));

        // 6. (Opzionale ma consigliato) Rimuove il vecchio ruolo "standard"
        kc.realm(realm).users().get(userId).roles().realmLevel().remove(List.of(standardRole));
    }
}