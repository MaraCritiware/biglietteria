package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.service.KeycloakAdminService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/profilo")
public class ProfiloController {

    private final KeycloakAdminService keycloakAdminService;

    public ProfiloController(KeycloakAdminService keycloakAdminService) {
        this.keycloakAdminService = keycloakAdminService;
    }

    @PostMapping("/abbonamento")
    public String diventaAbbonato(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            PrivilegedAudit.run(PrivilegedAudit.Action.ATTIVA_ABBONAMENTO,
                    () -> keycloakAdminService.promoteUserToAbbonato(userId));
            
            // Aggiorna la sessione di sicurezza corrente
            List<GrantedAuthority> updatedAuthorities = new ArrayList<>(token.getAuthorities());
            updatedAuthorities.add(new SimpleGrantedAuthority("ROLE_utente_abbonato"));
            Authentication newAuth = new OAuth2AuthenticationToken(token.getPrincipal(), updatedAuthorities, token.getAuthorizedClientRegistrationId());
            SecurityContextHolder.getContext().setAuthentication(newAuth);
            
            return "redirect:/utente_abbonato_dashboard?abbonamento=successo";
        }
        return "redirect:/";
    }

    @PostMapping("/abbonamento/annulla")
    public String annullaAbbonamento(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            PrivilegedAudit.run(PrivilegedAudit.Action.REVOCA_ABBONAMENTO,
                    () -> keycloakAdminService.demoteUserFromAbbonato(userId));
            
            // Aggiorna la sessione di sicurezza corrente
            List<GrantedAuthority> updatedAuthorities = token.getAuthorities().stream()
                    .filter(auth -> !auth.getAuthority().equals("ROLE_utente_abbonato"))
                    .collect(Collectors.toList());
            
            Authentication newAuth = new OAuth2AuthenticationToken(
                token.getPrincipal(), 
                updatedAuthorities, 
                token.getAuthorizedClientRegistrationId()
            );
            SecurityContextHolder.getContext().setAuthentication(newAuth);
            
            return "redirect:/utente_base_dashboard?recesso=successo";
        }
        return "redirect:/";
    }
}
