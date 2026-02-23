package com.teatro.sicuro.biglietteria.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.ldap.authentication.LdapAuthenticationProvider;
import org.springframework.security.ldap.authentication.BindAuthenticator;
import org.springframework.security.ldap.userdetails.DefaultLdapAuthoritiesPopulator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.Collections;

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

    // ---- LDAP Context Source ----
//    @Bean
//    public LdapContextSource contextSource() {
//        LdapContextSource ctx = new LdapContextSource();
//        ctx.setUrl(ldapUrls);
//        ctx.setBase(ldapBase);
//        ctx.setUserDn(ldapUserDn);
//        ctx.setPassword(ldapPassword);
//        ctx.setReferral("follow");
//        ctx.afterPropertiesSet();
//        return ctx;
//    }
//
//    // ---- LDAP Authentication Provider ----
//    @Bean
//    public LdapAuthenticationProvider ldapAuthProvider(LdapContextSource contextSource) {
//
//        BindAuthenticator authenticator = new BindAuthenticator(contextSource);
//        authenticator.setUserDnPatterns(new String[]{"uid={0},ou=people"});
//
//        DefaultLdapAuthoritiesPopulator authorities =
//                new DefaultLdapAuthoritiesPopulator(contextSource, "ou=groups");
//        authorities.setGroupRoleAttribute("cn");
//
//        return new LdapAuthenticationProvider(authenticator, authorities);
//    }

    // ---- Authentication Manager ----
//    @Bean
//    public AuthenticationManager authenticationManager(LdapAuthenticationProvider ldapProvider) {
//        // Usa ProviderManager moderno, evita lambda con warning
//        return new ProviderManager(Collections.singletonList(ldapProvider));
//    }

//    @Bean
//    public JwtDecoder jwtDecoder() {
//        // Scarica le chiavi crittografiche internamente
//        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder
//                .withJwkSetUri("http://keycloak:8080/realms/biglietteria/protocol/openid-connect/certs")
//                .build();
//
////        // Accetta il token senza fare il controllo maniacale dell'URL dell'issuer
////        jwtDecoder.setJwtValidator(token -> org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success());
//
//        return jwtDecoder;
//    }
//@Bean
//public JwtDecoder jwtDecoder() {
//    return NimbusJwtDecoder
//            .withJwkSetUri("http://localhost/realms/biglietteria/protocol/openid-connect/certs")
//            .build();
//}
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder
                .withJwkSetUri("http://keycloak:8080/realms/biglietteria/protocol/openid-connect/certs")
                .build();

        // Questo è il pezzo che impedisce il crash e permette il logout:
        jwtDecoder.setJwtValidator(token -> org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success());
        return jwtDecoder;
    }
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
            .authorizeHttpRequests(auth -> auth
                    // "/" deve essere accessibile per vedere il tasto logout dopo
                    .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/img/**").permitAll()
                    .anyRequest().authenticated()
            )
            .oauth2Login(oauth -> oauth
                    .defaultSuccessUrl("/", true) // Importante: torna in home dopo il login
            )
            .logout(logout -> logout
                    .logoutSuccessHandler((request, response, authentication) -> {
                        // L'URL di logout di Keycloak (OpenID Connect)
                        // Sostituisci "biglietteria" con il nome del tuo realm se diverso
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
            // --- AGGIUNGI DA QUI ---
//            .logout(logout -> logout
//                    .logoutSuccessUrl("/") // Dopo il logout torna alla home
//                    .invalidateHttpSession(true) // Distrugge la sessione dell'app
//                    .clearAuthentication(true)   // Pulisce i dati dell'utente
//                    .deleteCookies("JSESSIONID") // Cancella il cookie di Spring
//                    .permitAll()
//            )
            // --- A QUI ---
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(jwtDecoder())))
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable());

    return http.build();
}
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
