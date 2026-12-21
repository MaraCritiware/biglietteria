package com.teatro.sicuro.biglietteria.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public final class TokenRevocationLogoutHandler implements LogoutHandler {
    private static final Logger log = LoggerFactory.getLogger(TokenRevocationLogoutHandler.class);
    private final OAuth2AuthorizedClientService clients;
    private final RestClient http;

    public TokenRevocationLogoutHandler(OAuth2AuthorizedClientService clients) {
        this.clients = clients;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(2000);
        http = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication auth) {
        if (!(auth instanceof OAuth2AuthenticationToken user)
                || !"keycloak".equals(user.getAuthorizedClientRegistrationId())) return;
        try {
            var client = clients.loadAuthorizedClient("keycloak", user.getName());
            if (client == null) return;
            var registration = client.getClientRegistration();
            if (client.getRefreshToken() != null) {
                revoke(registration, "refresh_token", client.getRefreshToken().getTokenValue());
            }
            revoke(registration, "access_token", client.getAccessToken().getTokenValue());
            clients.removeAuthorizedClient("keycloak", user.getName());
        } catch (RuntimeException e) {
            log.warn("Pulizia client OAuth non completata ({})", e.getClass().getSimpleName());
        }
    }

    private void revoke(ClientRegistration client, String hint, String token) {
        try {
            var endpoint = java.net.URI.create(client.getProviderDetails().getTokenUri()).resolve("revoke");
            if (!"https".equals(endpoint.getScheme())) throw new IllegalStateException();
            var form = new LinkedMultiValueMap<String, String>();
            form.add("token_type_hint", hint);
            form.add("token", token);
            http.post().uri(endpoint).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .headers(h -> h.setBasicAuth(client.getClientId(), client.getClientSecret()))
                    .body(form).retrieve().toBodilessEntity();
        } catch (RuntimeException e) {
            // Un guasto remoto non deve impedire il logout locale.
            log.warn("Revoca {} non confermata ({})", hint, e.getClass().getSimpleName());
        }
    }
}
