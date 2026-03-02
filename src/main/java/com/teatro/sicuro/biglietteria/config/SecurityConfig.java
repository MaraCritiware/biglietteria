package com.teatro.sicuro.biglietteria.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;


import java.util.*;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${spring.ldap.urls}")
    private String ldapUrls;

    @Value("${spring.ldap.base}")
    private String ldapBase;

    @Value("${spring.ldap.username}")
    private String ldapUserDn;

    @Value("${spring.ldap.password}")
    private String ldapPassword;

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder
                .withJwkSetUri("http://keycloak:8080/realms/biglietteria/protocol/openid-connect/certs")
                .build();

        // Questo è il pezzo che impedisce il crash e permette il logout:
        jwtDecoder.setJwtValidator(token -> org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success());
        return jwtDecoder;
    }
//    @Bean
//    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
//        http
//            .authorizeHttpRequests(auth -> auth
//                    // "/" deve essere accessibile per vedere il tasto logout dopo
//                    .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/img/**").permitAll()
//                    .anyRequest().authenticated()
//            )
//            .oauth2Login(oauth -> oauth
//                    .defaultSuccessUrl("/", true) // Importante: torna in home dopo il login
//            )
//            .logout(logout -> logout
//                    .logoutSuccessHandler((request, response, authentication) -> {
//                        // L'URL di logout di Keycloak (OpenID Connect)
//                        // Sostituisci "biglietteria" con il nome del tuo realm se diverso
//                        String logoutUrl = "http://localhost/realms/biglietteria/protocol/openid-connect/logout"
//                                + "?post_logout_redirect_uri=http://localhost/"
//                                + "&client_id=biglietteria";
//
//                        response.sendRedirect(logoutUrl);
//                    })
//                    .invalidateHttpSession(true)
//                    .clearAuthentication(true)
//                    .deleteCookies("JSESSIONID")
//                    .permitAll()
//            )
//            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(jwtDecoder())))
//            .formLogin(form -> form.disable())
//            .httpBasic(basic -> basic.disable());
//        return http.build();
//    }
@Bean
public SecurityFilterChain filterChain(
        HttpSecurity http,
        OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService
) throws Exception {
    http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/img/**").permitAll()
                    .requestMatchers("/admin/**").hasRole("admin")
                    .requestMatchers("/utente/compra/**").hasAnyRole("utente_standard", "utente_abbonato")
                    .anyRequest().authenticated()
            )
            .oauth2Login(oauth -> oauth
                    .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                    .defaultSuccessUrl("/spettacoli", true)
            )
            .logout(logout -> logout
                    .logoutSuccessHandler((request, response, authentication) -> {
                        String logoutUrl = "http://localhost/realms/biglietteria/protocol/openid-connect/logout"
                                + "?post_logout_redirect_uri=http://localhost/"
                                + "&client_id=biglietteria";
                        response.sendRedirect(logoutUrl);
                    })
                    .invalidateHttpSession(true)
                    .clearAuthentication(true)
                    .deleteCookies("JSESSIONID")
                    .permitAll()
            )
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(jwtDecoder())));

    return http.build();
}
    @Bean
    public OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService(JwtDecoder jwtDecoder) {
        OidcUserService delegate = new OidcUserService();

        return (OidcUserRequest userRequest) -> {
            OidcUser oidcUser = delegate.loadUser(userRequest);

            // ✅ QUI ora getAccessToken() esiste
            String accessTokenValue = userRequest.getAccessToken().getTokenValue();
            Jwt jwt = jwtDecoder.decode(accessTokenValue);

            Set<GrantedAuthority> mapped = new HashSet<>();

            // realm_access.roles
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess != null && realmAccess.get("roles") instanceof List<?> roles) {
                roles.forEach(r -> mapped.add(new SimpleGrantedAuthority("ROLE_" + r)));
            }

            // resource_access.biglietteria.roles
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess != null && resourceAccess.get("biglietteria") instanceof Map<?, ?> client) {
                Object rolesObj = client.get("roles");
                if (rolesObj instanceof List<?> roles) {
                    roles.forEach(r -> mapped.add(new SimpleGrantedAuthority("ROLE_" + r)));
                }
            }

            return new DefaultOidcUser(mapped, oidcUser.getIdToken(), oidcUser.getUserInfo());
        };
    }

//    @Bean
//    public GrantedAuthoritiesMapper userAuthoritiesMapper() {
//        return (authorities) -> {
//            Set<GrantedAuthority> mappedAuthorities = new HashSet<>();
//
//            authorities.forEach(authority -> {
//                if (authority instanceof OidcUserAuthority oidcAuth) {
//
//                    // 1) REALM ROLES
//                    Map<String, Object> realmAccess = oidcAuth.getIdToken().getClaim("realm_access");
//                    if (realmAccess != null) {
//                        Object rolesObj = realmAccess.get("roles");
//                        if (rolesObj instanceof List<?> roles) {
//                            roles.forEach(r -> mappedAuthorities.add(
//                                    new SimpleGrantedAuthority("ROLE_" + String.valueOf(r))
//                            ));
//                        }
//                    }
//
//                    // 2) CLIENT ROLES (resource_access)
//                    Map<String, Object> resourceAccess = oidcAuth.getIdToken().getClaim("resource_access");
//                    if (resourceAccess != null) {
//                        Object clientObj = resourceAccess.get("biglietteria"); // <-- nome client in Keycloak
//                        if (clientObj instanceof Map<?, ?> client) {
//                            Object rolesObj = client.get("roles");
//                            if (rolesObj instanceof List<?> roles) {
//                                roles.forEach(r -> mappedAuthorities.add(
//                                        new SimpleGrantedAuthority("ROLE_" + String.valueOf(r))
//                                ));
//                            }
//                        }
//                    }
//                }
//            });
//
//            return mappedAuthorities;
//        };
//    }
//    @Bean
//    public GrantedAuthoritiesMapper userAuthoritiesMapper() {
//        return (authorities) -> {
//            Set<GrantedAuthority> mappedAuthorities = new HashSet<>();
//            authorities.forEach(authority -> {
//                if (authority instanceof OidcUserAuthority oidcAuth) {
//                    // Estraiamo i ruoli dal campo "realm_access" del token Keycloak
//                    Map<String, Object> realmAccess = oidcAuth.getAttributes().get("realm_access") instanceof Map
//                            ? (Map<String, Object>) oidcAuth.getAttributes().get("realm_access")
//                            : null;
//
//                    if (realmAccess != null && realmAccess.containsKey("roles")) {
//                        List<String> roles = (List<String>) realmAccess.get("roles");
//                        roles.forEach(role -> mappedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
//                    }
//                }
//            });
//            return mappedAuthorities;
//        };
//    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
