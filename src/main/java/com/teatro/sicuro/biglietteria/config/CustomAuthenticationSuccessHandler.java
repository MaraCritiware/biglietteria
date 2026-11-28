package com.teatro.sicuro.biglietteria.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class CustomAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private static final Logger logger = LoggerFactory.getLogger(CustomAuthenticationSuccessHandler.class);

    private static final List<String> ROLE_HIERARCHY = List.of(
            "ROLE_admin",
            "ROLE_operatore_botteghino",
            "ROLE_utente_abbonato",
            "ROLE_utente_base"
    );

    public CustomAuthenticationSuccessHandler() {
        // Costruttore vuoto, nessuna dipendenza esterna.
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws ServletException, IOException {
        String targetUrl = determineTargetUrl(authentication);
        logger.info("Utente autenticato. Ruolo più alto determinato: {}. Reindirizzamento a: {}", findHighestRole(authentication).orElse("N/A"), targetUrl);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }

    private String determineTargetUrl(Authentication authentication) {
        Optional<String> highestRoleOpt = findHighestRole(authentication);

        if (highestRoleOpt.isPresent()) {
            String highestRole = highestRoleOpt.get();
            // Applica la convenzione: ROLE_utente_base -> utente_base
            String roleName = highestRole.replace("ROLE_", "").toLowerCase();
            // Costruisce l'URL secondo la nuova convenzione: utente_base -> /utente_base_dashboard
            return "/" + roleName + "_dashboard";
        }

        logger.warn("L'utente non ha un ruolo noto nella gerarchia. Reindirizzamento alla homepage di fallback.");
        return "/";
    }

    private Optional<String> findHighestRole(Authentication authentication) {
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return ROLE_HIERARCHY.stream()
                .filter(roles::contains)
                .findFirst();
    }
}
