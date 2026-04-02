//package com.teatro.sicuro.biglietteria.controller;
//
//import com.teatro.sicuro.biglietteria.service.KeycloakAdminService;
//import org.springframework.security.core.authority.SimpleGrantedAuthority;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.stereotype.Controller;
//import org.springframework.web.bind.annotation.GetMapping;
//
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.GrantedAuthority;
//import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.stream.Collectors;
//
//import com.teatro.sicuro.biglietteria.model.Settore;
//import com.teatro.sicuro.biglietteria.model.Spettacolo;
//import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
//import org.springframework.ui.Model;
//import org.springframework.web.bind.annotation.ModelAttribute;
//import org.springframework.web.bind.annotation.PostMapping;
//
//@Controller
//public class WebController {
//
//    private final SpettacoloRepository spettacoloRepository;
//    private final KeycloakAdminService keycloakAdminService;
//
//    public WebController(SpettacoloRepository spettacoloRepository,
//                         KeycloakAdminService keycloakAdminService) {
//        this.spettacoloRepository = spettacoloRepository;
//        this.keycloakAdminService = keycloakAdminService;
//    }
//
//
//    @GetMapping("/")
//    public String home() {
//        // Cerca il file index.html nella cartella templates
//        return "index";
//    }
//
////    @GetMapping("/spettacoli")
////    public String listaSpettacoli(Model model) {
////        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
////        return "spettacoli";
////    }
//
//    // MOSTRA IL FORM (Solo Admin)
////    @GetMapping("/admin/nuovo-spettacolo")
////    public String nuovoSpettacolo(Model model) {
////        Spettacolo spettacolo = new Spettacolo();
////        // Aggiungiamo un settore vuoto di default per inizializzare il form
////        spettacolo.addSettore(new Settore());
////        model.addAttribute("spettacolo", spettacolo);
////        return "form-spettacolo";
////
////    }
//
//    @GetMapping("/spettacoli")
//    public String listaSpettacoli(Model model, Authentication authentication) {
//            model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
//            // Aggiungiamo i ruoli al modello per il debug
//            if (authentication != null && authentication.isAuthenticated()) {
//                List<String> authorities = authentication.getAuthorities().stream()
//                        .map(GrantedAuthority::getAuthority)
//                        .collect(Collectors.toList());
//                model.addAttribute("userRoles", authorities);
//            }
//            return "spettacoli";
//    }
//
//    // SALVA NEL DB (Solo Admin)
//    @PostMapping("/admin/salva")
//    public String salvaSpettacolo(@ModelAttribute Spettacolo spettacolo) {
//        // Assicuriamoci che la relazione bidirezionale sia corretta
//        // per ogni settore prima di salvare.
//        for (Settore settore : spettacolo.getSettori()) {
//            settore.setSpettacolo(spettacolo);
//        }
//        spettacoloRepository.save(spettacolo);
//        return "redirect:/spettacoli";
//    }
//
//    @PostMapping("/utente/abbonati")
//    public String diventaAbbonato(Authentication authentication) {
//        if (authentication instanceof OAuth2AuthenticationToken token) {
//            String userId = token.getPrincipal().getName();
//            keycloakAdminService.promoteUserToAbbonato(userId);
//
//            // --- INIZIA LA MAGIA ---
//            // 1. Prendi le autorità (ruoli) attuali
//            List<GrantedAuthority> updatedAuthorities = new ArrayList<>(token.getAuthorities());
//            // 2. Aggiungi il nuovo ruolo
//            updatedAuthorities.add(new SimpleGrantedAuthority("ROLE_utente_abbonato"));
//            // 3. Rimuovi il vecchio ruolo (opzionale ma pulito)
////            updatedAuthorities.removeIf(auth -> auth.getAuthority().equals("ROLE_utente_base"));
//
//            // 4. Crea una nuova autenticazione con i ruoli aggiornati
//            Authentication newAuth = new OAuth2AuthenticationToken(
//                    token.getPrincipal(),
//                    updatedAuthorities,
//                    token.getAuthorizedClientRegistrationId()
//            );
//
//            // 5. Aggiorna il contesto di sicurezza della sessione corrente
//            SecurityContextHolder.getContext().setAuthentication(newAuth);
//            // --- FINE DELLA MAGIA ---
//
//            return "redirect:/spettacoli?abbonamento=successo"; // Torna agli spettacoli con un messaggio
//        }
//        return "redirect:/spettacoli";
//    }
//
//    @GetMapping("/abbonamento-successo")
//    public String paginaSuccessoAbbonamento() {
//        return "abbonamento-successo"; // Nome del file HTML da creare
//    }
//}
//
package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.service.KeycloakAdminService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import com.teatro.sicuro.biglietteria.model.Settore;
import com.teatro.sicuro.biglietteria.model.Spettacolo;
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class WebController {

    private final SpettacoloRepository spettacoloRepository;
    private final KeycloakAdminService keycloakAdminService;

    public WebController(SpettacoloRepository spettacoloRepository,
                         KeycloakAdminService keycloakAdminService) {
        this.spettacoloRepository = spettacoloRepository;
        this.keycloakAdminService = keycloakAdminService;
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/spettacoli")
    public String listaSpettacoli(Model model, Authentication authentication) {
        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());

        String effectiveRole = "guest"; // Default per utenti non autenticati

        if (authentication != null && authentication.isAuthenticated()) {
            // 1. Estrai i nomi dei ruoli puliti (es. "admin", "utente_base")
            Set<String> roles = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(auth -> auth.replace("ROLE_", ""))
                    .collect(Collectors.toSet());

            // 2. Determina il ruolo "effettivo" con la logica di priorità
            if (roles.contains("admin")) {
                effectiveRole = "admin";
            } else if (roles.contains("operatore_botteghino")) {
                effectiveRole = "operatore_botteghino";
            } else if (roles.contains("utente_abbonato")) {
                effectiveRole = "utente_abbonato";
            } else if (roles.contains("utente_base")) {
                effectiveRole = "utente_base";
            }
        }

        // 3. Aggiungi il ruolo effettivo al modello per la vista
        model.addAttribute("effectiveRole", effectiveRole);
        // Aggiungo anche i ruoli originali se servono per debug, ma la logica si baserà su effectiveRole
        if (authentication != null) {
            model.addAttribute("userRoles", authentication.getAuthorities());
        }


        return "spettacoli";
    }

    // SALVA NEL DB (Solo Admin)
    @PostMapping("/admin/salva")
    public String salvaSpettacolo(@ModelAttribute Spettacolo spettacolo) {
        // Assicuriamoci che la relazione bidirezionale sia corretta
        for (Settore settore : spettacolo.getSettori()) {
            settore.setSpettacolo(spettacolo);
        }
        spettacoloRepository.save(spettacolo);
        return "redirect:/spettacoli";
    }

    @PostMapping("/utente/abbonati")
    public String diventaAbbonato(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            keycloakAdminService.promoteUserToAbbonato(userId);

            // --- Aggiorna il contesto di sicurezza per la sessione corrente ---
            List<GrantedAuthority> updatedAuthorities = new ArrayList<>(token.getAuthorities());
            updatedAuthorities.add(new SimpleGrantedAuthority("ROLE_utente_abbonato"));
            // Non rimuoviamo utente_base, la logica di priorità lo gestirà

            Authentication newAuth = new OAuth2AuthenticationToken(
                    token.getPrincipal(),
                    updatedAuthorities,
                    token.getAuthorizedClientRegistrationId()
            );

            SecurityContextHolder.getContext().setAuthentication(newAuth);
            // --- Fine aggiornamento ---

            return "redirect:/spettacoli?abbonamento=successo";
        }
        return "redirect:/spettacoli";
    }

    @PostMapping("/utente/cancella-abbonamento")
    public String cancellaAbbonamento(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            keycloakAdminService.demoteUserFromAbbonato(userId);

            // Aggiorna il contesto di sicurezza rimuovendo il ruolo abbonato
            List<GrantedAuthority> updatedAuthorities = new ArrayList<>(token.getAuthorities());
            updatedAuthorities.removeIf(auth -> auth.getAuthority().equals("ROLE_utente_abbonato"));

            Authentication newAuth = new OAuth2AuthenticationToken(
                    token.getPrincipal(),
                    updatedAuthorities,
                    token.getAuthorizedClientRegistrationId()
            );

            SecurityContextHolder.getContext().setAuthentication(newAuth);

            return "redirect:/spettacoli?recesso=successo";
        }
        return "redirect:/spettacoli";
    }

    @GetMapping("/abbonamento-successo")
    public String paginaSuccessoAbbonamento() {
        return "abbonamento-successo";
    }
}