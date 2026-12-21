package com.teatro.sicuro.biglietteria.config;

import com.teatro.sicuro.biglietteria.service.KeycloakAuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public CustomAuthenticationSuccessHandler customAuthenticationSuccessHandler() {
        return new CustomAuthenticationSuccessHandler();
    }

    @Bean
    public AuthorizationManager<RequestAuthorizationContext> keycloakAuthorizationManager(
            KeycloakAuthorizationService authorizationService,
            OAuth2AuthorizedClientService clientService) {
        
        return (authenticationSupplier, requestContext) -> {
            Authentication authentication = authenticationSupplier.get();
            
            if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
                return new AuthorizationDecision(false);
            }

            String accessToken = getAccessToken(authentication, clientService);
            if (accessToken == null) {
                return new AuthorizationDecision(false);
            }

            HttpServletRequest request = requestContext.getRequest();
            String uri = request.getRequestURI();

            boolean isPermitted = authorizationService.canAccess(accessToken, uri);
            
            return new AuthorizationDecision(isPermitted);
        };
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService,
            CustomAuthenticationSuccessHandler customAuthenticationSuccessHandler,
            AuthorizationManager<RequestAuthorizationContext> keycloakAuthorizationManager,
            TokenRevocationLogoutHandler revocationHandler
    ) throws Exception {
        http
                // Policy CORS esplicita (NIST SI-2 / IriusRisk C-SPRINGBOOT-APPLICATION-SERVER-CNT-06)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Protezione CSRF abilitata tramite cookie per compatibilità SPA / Thymeleaf (NIST SI-2 / OWASP)
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/favicon.ico", "/error", "/access-denied",
                                "/css/**", "/js/**", "/img/**", "/.well-known/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/components/lista-spettacoli").permitAll()
                        .anyRequest().access(keycloakAuthorizationManager)
                )
                .oauth2Login(oauth -> oauth
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                        .successHandler(customAuthenticationSuccessHandler)
                )
                .logout(logout -> logout
                        .addLogoutHandler(revocationHandler)
                        .logoutSuccessHandler((request, response, authentication) -> {
                            String logoutUrl = "https://localhost/realms/biglietteria/protocol/openid-connect/logout"
                                    + "?post_logout_redirect_uri=https://localhost/"
                                    + "&client_id=biglietteria";
                            response.sendRedirect(logoutUrl);
                        })
                        .permitAll()
                )
                .exceptionHandling(exceptions -> exceptions
                    .accessDeniedPage("/access-denied")
                );
        return http.build();
    }

    @Bean
    public OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService(JwtDecoder jwtDecoder) {
        OidcUserService delegate = new OidcUserService();
        return (userRequest) -> {
            OidcUser oidcUser = delegate.loadUser(userRequest);
            Jwt jwt = jwtDecoder.decode(userRequest.getAccessToken().getTokenValue());

            Set<GrantedAuthority> mappedAuthorities = new HashSet<>();
            
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess != null && realmAccess.get("roles") instanceof List) {
                ((List<String>) realmAccess.get("roles")).forEach(roleName ->
                    mappedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + roleName))
                );
            }

            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess != null && resourceAccess.get("biglietteria") instanceof Map) {
                Map<String, Object> clientAccess = (Map<String, Object>) resourceAccess.get("biglietteria");
                if (clientAccess.get("roles") instanceof List) {
                    ((List<String>) clientAccess.get("roles")).forEach(roleName ->
                        mappedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + roleName))
                    );
                }
            }
            
            return new DefaultOidcUser(mappedAuthorities, oidcUser.getIdToken(), oidcUser.getUserInfo());
        };
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${spring.security.oauth2.client.provider.keycloak.jwk-set-uri}") String jwks) {
        return NimbusJwtDecoder.withJwkSetUri(jwks).build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("https://localhost"));
        configuration.setAllowedMethods(List.of("GET", "POST", "HEAD"));
        configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "Accept"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private String getAccessToken(Authentication authentication, OAuth2AuthorizedClientService clientService) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            OAuth2AuthorizedClient client = clientService.loadAuthorizedClient(
                token.getAuthorizedClientRegistrationId(),
                token.getName()
            );
            if (client != null && client.getAccessToken() != null) {
                return client.getAccessToken().getTokenValue();
            }
        }
        return null;
    }
}
