//package com.teatro.sicuro.biglietteria.service;
//
//import org.keycloak.admin.client.Keycloak;
//import org.keycloak.admin.client.KeycloakBuilder;
//import org.keycloak.representations.idm.RoleRepresentation;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//
//import java.util.List;
//
//@Service
//public class KeycloakAdminService {
//
//    // 1. Iniezione dei valori di configurazione da Vault/application.yml
//    @Value("${keycloak.admin.server-url}")
//    private String serverUrl;
//
//    @Value("${keycloak.admin.realm}")
//    private String realm;
//
//    @Value("${keycloak.admin.client-id}")
//    private String clientId;
//
//    @Value("${keycloak.admin.client-secret}")
//    private String clientSecret;
//
//    private Keycloak keycloak;
//
//    // 2. Metodo per inizializzare la connessione a Keycloak
//    private Keycloak getKeycloakInstance() {
//        if (keycloak == null) {
//            keycloak = KeycloakBuilder.builder()
//                    .serverUrl(serverUrl)
//                    .realm(realm)
//                    .grantType("client_credentials") // Autenticazione "da server a server"
//                    .clientId(clientId)
//                    .clientSecret(clientSecret)
//                    .build();
//        }
//        return keycloak;
//    }
//
//    // 3. Metodo principale per promuovere l'utente
//    public void promoteUserToAbbonato(String userId) {
//        // Ottiene un'istanza del client di amministrazione
//        Keycloak kc = getKeycloakInstance();
//
//        // 4. Cerca i ruoli che ci interessano nel realm di Keycloak
//        RoleRepresentation abbonatoRole = kc.realm(realm).roles().get("utente_abbonato").toRepresentation();
//        RoleRepresentation standardRole = kc.realm(realm).roles().get("utente_base").toRepresentation();
//
//        // 5. Assegna il nuovo ruolo "abbonato" all'utente
//        kc.realm(realm).users().get(userId).roles().realmLevel().add(List.of(abbonatoRole));
//
//        // 6. (Opzionale ma consigliato) Rimuove il vecchio ruolo "standard"
//        kc.realm(realm).users().get(userId).roles().realmLevel().remove(List.of(standardRole));
//    }
//}
package com.teatro.sicuro.biglietteria.service;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.representations.idm.RoleRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class KeycloakAdminService {

    @Value("${keycloak.admin.server-url}")
    private String serverUrl;

    @Value("${keycloak.admin.realm}")
    private String realm;

    @Value("${keycloak.admin.client-id}")
    private String clientId;

    @Value("${keycloak.admin.client-secret}")
    private String clientSecret;

    private Keycloak keycloak;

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

    // Metodo helper per ottenere un RoleRepresentation per un ruolo realm-level
    private Optional<RoleRepresentation> getRealmRole(String roleName) {
        Keycloak kc = getKeycloakInstance();
        try {
            return Optional.of(kc.realm(realm).roles().get(roleName).toRepresentation());
        } catch (jakarta.ws.rs.NotFoundException e) {
            System.err.println("ERRORE: Ruolo '" + roleName + "' non trovato nel realm Keycloak. Messaggio: " + e.getMessage());
            return Optional.empty();
        }
    }

    // Metodo principale per promuovere l'utente
    public void promoteUserToAbbonato(String userId) { // userId è l'UUID interno di Keycloak
        Keycloak kc = getKeycloakInstance();

        // 1. Ottieni i RoleRepresentation per i ruoli di interesse
        RoleRepresentation abbonatoRole = getRealmRole("utente_abbonato")
                .orElseThrow(() -> new RuntimeException("Ruolo 'utente_abbonato' non trovato in Keycloak. Impossibile promuovere l'utente."));
        RoleRepresentation standardRole = getRealmRole("utente_base")
                .orElseThrow(() -> new RuntimeException("Ruolo 'utente_base' non trovato in Keycloak. Impossibile declassare l'utente."));

        // 2. Ottieni i ruoli attuali dell'utente a livello di realm
        List<RoleRepresentation> currentUserRealmRoles = kc.realm(realm).users().get(userId).roles().realmLevel().listAll();

        // 3. Aggiungi il ruolo 'utente_abbonato' se l'utente non lo possiede già
        boolean hasAbbonatoRole = currentUserRealmRoles.stream()
                .anyMatch(role -> role.getName().equals(abbonatoRole.getName()));

        if (!hasAbbonatoRole) {
            kc.realm(realm).users().get(userId).roles().realmLevel().add(List.of(abbonatoRole));
            System.out.println("Aggiunto ruolo 'utente_abbonato' all'utente: " + userId);
        } else {
            System.out.println("L'utente " + userId + " possiede già il ruolo 'utente_abbonato'. Salto l'aggiunta.");
        }

        // 4. Rimuovi il ruolo 'utente_base' se l'utente lo possiede
        boolean hasStandardRole = currentUserRealmRoles.stream()
                .anyMatch(role -> role.getName().equals(standardRole.getName()));

        if (hasStandardRole) {
            kc.realm(realm).users().get(userId).roles().realmLevel().remove(List.of(standardRole));
            System.out.println("Rimosso ruolo 'utente_base' dall'utente: " + userId);
        } else {
            System.out.println("L'utente " + userId + " non possiede il ruolo 'utente_base'. Salto la rimozione.");
        }
    }

    public void demoteUserFromAbbonato(String userId) {
        Keycloak kc = getKeycloakInstance();

        RoleRepresentation abbonatoRole = getRealmRole("utente_abbonato")
                .orElseThrow(() -> new RuntimeException("Ruolo 'utente_abbonato' non trovato. Impossibile declassare l'utente."));

        // Rimuove il ruolo 'utente_abbonato' se presente
        List<RoleRepresentation> currentUserRoles = kc.realm(realm).users().get(userId).roles().realmLevel().listEffective();
        boolean hasAbbonatoRole = currentUserRoles.stream()
                .anyMatch(role -> role.getName().equals(abbonatoRole.getName()));

        if (hasAbbonatoRole) {
            kc.realm(realm).users().get(userId).roles().realmLevel().remove(List.of(abbonatoRole));
            System.out.println("Rimosso ruolo 'utente_abbonato' dall'utente: " + userId);
        } else {
            System.out.println("L'utente " + userId + " non possiede il ruolo 'utente_abbonato'.");
        }
    }
}