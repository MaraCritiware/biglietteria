package com.teatro.sicuro.biglietteria;

import com.teatro.sicuro.biglietteria.config.SecurityConfig;
import com.teatro.sicuro.biglietteria.config.TokenRevocationLogoutHandler;
import com.teatro.sicuro.biglietteria.service.KeycloakAuthorizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig({SecurityConfig.class, TokenRevocationLogoutHandler.class, AccessControlTests.Probe.class})
@TestPropertySource(properties="spring.security.oauth2.client.provider.keycloak.jwk-set-uri=https://example.invalid/jwks")
class AccessControlTests {
    @EnableWebMvc
    @RestController
    static class Probe {
        @GetMapping({"/components/lista-spettacoli", "/components/altro", "/admin_dashboard", "/operatore_botteghino_dashboard",
                "/spettacoli/nuovo", "/spettacoli/{id}/repliche/nuova"})
        String component() { return "ok"; }

        @PostMapping({"/spettacoli", "/spettacoli/{id}/repliche", "/acquisti/{id}/biglietti"})
        String change() { return "ok"; }
    }

    @MockBean KeycloakAuthorizationService uma;
    @MockBean OAuth2AuthorizedClientService clients;
    @MockBean ClientRegistrationRepository registrations;
    MockMvc mvc;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void publicCatalogueDoesNotRequireUma() throws Exception {
        mvc.perform(get("/components/lista-spettacoli")).andExpect(status().isOk());
        verifyNoInteractions(uma);
    }

    @Test
    void anonymousCannotReadDashboard() throws Exception {
        mvc.perform(get("/admin_dashboard")).andExpect(status().is3xxRedirection());
        verifyNoInteractions(uma);
    }

    @ParameterizedTest
    @CsvSource({
        "GET,/admin_dashboard",
        "GET,/operatore_botteghino_dashboard",
        "GET,/components/altro",
        "GET,/spettacoli/nuovo",
        "GET,/spettacoli/1/repliche/nuova",
        "POST,/spettacoli",
        "POST,/spettacoli/1/repliche",
        "POST,/acquisti/1/biglietti"
    })
    void followsUmaDecisionWithoutLocalRoles(String method, String uri) throws Exception {
        var client = mock(OAuth2AuthorizedClient.class);
        when(client.getAccessToken()).thenReturn(new OAuth2AccessToken(
            OAuth2AccessToken.TokenType.BEARER, "test", null, null));
        when(clients.loadAuthorizedClient(anyString(), anyString())).thenReturn(client);
        when(uma.canAccess("test", uri)).thenReturn(true, false);
        for (int expected : new int[]{200, 403}) {
            mvc.perform(request(HttpMethod.valueOf(method), uri).with(csrf()).with(oidcLogin()))
                .andExpect(status().is(expected));
        }
        verify(uma, times(2)).canAccess("test", uri);
    }
}
