package com.teatro.sicuro.biglietteria.controller;

import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.ResponseBody;

import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.*;


import java.util.LinkedHashMap;
import java.util.Map;

import com.teatro.sicuro.biglietteria.model.Spettacolo;
import org.springframework.beans.factory.annotation.Autowired; // <--- AGGIUNGI QUESTO
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class WebController {

    @Autowired
    private SpettacoloRepository spettacoloRepository;

    @Autowired
    private OAuth2AuthorizedClientService clientService;

    @GetMapping("/")
    public String home() {
        // Cerca il file index.html nella cartella templates
        return "index";
    }

    @GetMapping("/spettacoli")
    public String listaSpettacoli(Model model) {
        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
        return "spettacoli";
    }

    // MOSTRA IL FORM (Solo Admin)
    @GetMapping("/admin/nuovo-spettacolo")
    public String nuovoSpettacolo(Model model) {
        // Passiamo un oggetto vuoto al form
        model.addAttribute("spettacolo", new Spettacolo());
        return "form-spettacolo";
    }

    // SALVA NEL DB (Solo Admin)
    @PostMapping("/admin/salva")
    public String salvaSpettacolo(@ModelAttribute Spettacolo spettacolo) {
        spettacoloRepository.save(spettacolo);
        // Dopo il salvataggio, torna alla lista
        return "redirect:/spettacoli";
    }

//    @GetMapping("/token")
//    public Map<String, Object> token(Authentication authentication) {
//
//        Map<String, Object> out = new LinkedHashMap<>();
//
//        out.put("authClass", authentication == null ? null : authentication.getClass().getName());
//        out.put("name", authentication == null ? null : authentication.getName());
//
//        if (authentication != null) {
//            out.put("authorities",
//                    authentication.getAuthorities()
//                            .stream()
//                            .map(a -> a.getAuthority())
//                            .toList());
//        }
//
//        return out;
//    }

    @GetMapping("/debug-tokens")
    @ResponseBody
    public Map<String, Object> debugTokens(Authentication authentication) {

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("authClass", authentication == null ? null : authentication.getClass().getName());

        if (!(authentication instanceof OAuth2AuthenticationToken oat)) {
            out.put("error", "Not OAuth2AuthenticationToken");
            return out;
        }

        out.put("registrationId", oat.getAuthorizedClientRegistrationId());
        out.put("name", oat.getName());
        out.put("authorities", oat.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        out.put("principalClass", oat.getPrincipal().getClass().getName());

        // ID TOKEN claims (se OIDC)
        if (oat.getPrincipal() instanceof OidcUser oidc) {
            out.put("idTokenClaims", oidc.getIdToken().getClaims());
            out.put("userInfoClaims", oidc.getUserInfo() != null ? oidc.getUserInfo().getClaims() : null);
        }

        // ACCESS TOKEN payload (decodificato)
        OAuth2AuthorizedClient client =
                clientService.loadAuthorizedClient(oat.getAuthorizedClientRegistrationId(), oat.getName());

        if (client != null && client.getAccessToken() != null) {
            String at = client.getAccessToken().getTokenValue();
            out.put("accessTokenPayload", decodeJwtPayload(at)); // qui dentro cerchi realm_access / resource_access
            out.put("accessTokenScopes", client.getAccessToken().getScopes());
        } else {
            out.put("accessTokenPayload", null);
        }

        return out;
    }

    private String decodeJwtPayload(String jwt) {
        try {
            String[] parts = jwt.split("\\.");
            return new String(java.util.Base64.getUrlDecoder().decode(parts[1]));
        } catch (Exception e) {
            return "ERR: " + e;
        }
    }


//    @Bean
//    public CommandLineRunner caricaDati(SpettacoloRepository repository) {
//        return args -> {
//            // Carichiamo dei dati solo se il database è vuoto
//            if (repository.count() == 0) {
//                Spettacolo s1 = new Spettacolo();
//                s1.setTitolo("Il Lago dei Cigni");
//                s1.setPostiDisponibili(120);
//                repository.save(s1);
//
//                Spettacolo s2 = new Spettacolo();
//                s2.setTitolo("Lo Schiaccianoci");
//                s2.setPostiDisponibili(80);
//                repository.save(s2);
//
//                Spettacolo s3 = new Spettacolo();
//                s3.setTitolo("Giselle");
//                s3.setPostiDisponibili(50);
//                repository.save(s3);
//
//                System.out.println("Dati fittizi caricati con successo!");
//            }
//        };
//    }
}

