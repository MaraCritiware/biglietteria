package com.teatro.sicuro.biglietteria.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Service
public class KeycloakAuthorizationService {

    private static final Logger logger = LoggerFactory.getLogger(KeycloakAuthorizationService.class);

    private final String tokenEndpoint;
    private final String protectionApiEndpoint;
    private final String clientId;
    private final String clientSecret;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public KeycloakAuthorizationService(
            @Value("${spring.security.oauth2.client.provider.keycloak.token-uri}") String tokenEndpoint,
            @Value("${keycloak.admin.server-url}") String keycloakServerUrl,
            @Value("${keycloak.admin.realm}") String realm,
            @Value("${spring.security.oauth2.client.registration.keycloak.client-id}") String clientId,
            @Value("${spring.security.oauth2.client.registration.keycloak.client-secret}") String clientSecret) {

        this.tokenEndpoint = tokenEndpoint;
        this.protectionApiEndpoint = keycloakServerUrl + "/realms/" + realm + "/authz/protection";
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /**
     * Ogni chiamata rifà sempre discovery + autorizzazione da zero verso Keycloak,
     * senza nessuna cache: riflette sempre lo stato reale configurato in quel momento.
     */
    public boolean canAccess(String userAccessToken, String uri) {
        if (userAccessToken == null || uri == null) {
            return false;
        }
        try {
            String resourceId = discoverResourceId(uri);
            if (resourceId == null) {
                logger.warn("[AUTH-TEST] Nessuna risorsa trovata in Keycloak per l'URI: {}", uri);
                return false;
            }
            return requestAuthorization(userAccessToken, resourceId);
        } catch (Exception e) {
            logger.error("[AUTH-TEST] Errore durante il processo di autorizzazione UMA ({})", e.getClass().getSimpleName());
            return false;
        }
    }

    private String discoverResourceId(String uri) {
        logger.info("[AUTH-TEST] Fase 1 (Discovery): Cerco la risorsa per l'URI: {}", uri);
        String token = getAppToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<Void> entity = new HttpEntity<>(headers);
        String discoveryUrl = this.protectionApiEndpoint + "/resource_set?uri=" + uri + "&matchingUri=true";

        ResponseEntity<String> response = restTemplate.exchange(discoveryUrl, HttpMethod.GET, entity, String.class);

        try {
            JsonNode root = objectMapper.readTree(response.getBody());
            if (root.isArray() && !root.isEmpty()) {
                String resourceId = root.get(0).asText();
                logger.info("[AUTH-TEST] Risorsa trovata per l'URI '{}': ID={}", uri, resourceId);
                return resourceId;
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Errore parsing risposta discovery per l'URI: " + uri, e);
        }
    }

    /**
     * Nota: niente response_mode nella richiesta. In modalità di default,
     * Keycloak restituisce direttamente un token completo (con access_token)
     * se l'accesso è concesso, oppure un errore HTTP (401/403) se negato.
     * response_mode=verbose non è un valore accettato su questo endpoint.
     */
    private boolean requestAuthorization(String userAccessToken, String resourceId) {
        logger.info("[AUTH-TEST] Fase 2 (Authorization): Chiedo il permesso per la risorsa ID: {}", resourceId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setBearerAuth(userAccessToken);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("grant_type", "urn:ietf:params:oauth:grant-type:uma-ticket");
        map.add("audience", this.clientId);
        map.add("permission", resourceId);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(map, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(this.tokenEndpoint, HttpMethod.POST, entity, String.class);

            // Se arriviamo qui senza eccezione, la chiamata ha avuto successo (2xx)
            // e Keycloak ha concesso l'accesso, restituendo un access_token con la permission.
            boolean permitted = response.getStatusCode().is2xxSuccessful();

            if (permitted) {
                logger.info("[AUTH-TEST] Accesso CONSENTITO da Keycloak per la risorsa ID: {}", resourceId);
            } else {
                logger.warn("[AUTH-TEST] Accesso NEGATO da Keycloak per la risorsa ID: {}. HTTP {}", resourceId, response.getStatusCode().value());
            }
            return permitted;
        } catch (HttpClientErrorException e) {
            // Keycloak risponde con 401/403 e un body tipo {"error":"access_denied","error_description":"not_authorized"}
            // quando l'utente non soddisfa la policy collegata alla resource.
            logger.warn("[AUTH-TEST] Accesso NEGATO da Keycloak per la risorsa ID: {}. HTTP {}", resourceId, e.getStatusCode().value());
            return false;
        } catch (Exception e) {
            logger.error("[AUTH-TEST] Errore imprevisto durante la richiesta di autorizzazione ({})", e.getClass().getSimpleName());
            return false;
        }
    }

    private String getAppToken() {
        logger.info("[AUTH-TEST] Richiedo un nuovo token del Service Account.");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("grant_type", "client_credentials");
        map.add("client_id", this.clientId);
        map.add("client_secret", this.clientSecret);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(map, headers);
        ResponseEntity<String> response = restTemplate.exchange(this.tokenEndpoint, HttpMethod.POST, entity, String.class);

        try {
            JsonNode body = objectMapper.readTree(response.getBody());
            return body.get("access_token").asText();
        } catch (Exception e) {
            throw new RuntimeException("Errore parsing token del service account", e);
        }
    }
}