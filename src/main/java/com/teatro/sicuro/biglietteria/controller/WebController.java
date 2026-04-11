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

import org.springframework.web.bind.annotation.RequestParam;
import com.teatro.sicuro.biglietteria.model.*;
import com.teatro.sicuro.biglietteria.repository.BigliettoRepository;
import com.teatro.sicuro.biglietteria.repository.SettoreRepository;
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import com.teatro.sicuro.biglietteria.repository.UtenteRepository;
import com.teatro.sicuro.biglietteria.service.KeycloakAdminService;
import lombok.Data;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Optional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class WebController {

    private final SpettacoloRepository spettacoloRepository;
    private final SettoreRepository settoreRepository;
    private final UtenteRepository utenteRepository;
    private final BigliettoRepository bigliettoRepository;
    private final KeycloakAdminService keycloakAdminService;

    public WebController(SpettacoloRepository spettacoloRepository,
                         SettoreRepository settoreRepository,
                         UtenteRepository utenteRepository,
                         BigliettoRepository bigliettoRepository,
                         KeycloakAdminService keycloakAdminService) {
        this.spettacoloRepository = spettacoloRepository;
        this.settoreRepository = settoreRepository;
        this.utenteRepository = utenteRepository;
        this.bigliettoRepository = bigliettoRepository;
        this.keycloakAdminService = keycloakAdminService;
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/spettacoli")
    public String listaSpettacoli(Model model, Authentication authentication) {
        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
        model.addAttribute("effectiveRole", getEffectiveRole(authentication));
        model.addAttribute("carrello", new CarrelloDTO()); // Per il binding del form
        return "spettacoli";
    }

    @PostMapping("/utente/riepilogo-ordine")
    public String riepilogoOrdine(@ModelAttribute CarrelloDTO carrello, Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/";
        }

        List<RiepilogoArticolo> articoliRiepilogo = new ArrayList<>();
        BigDecimal prezzoTotale = BigDecimal.ZERO;

        for (ArticoloCarrelloDTO articolo : carrello.getArticoli()) {
            if (articolo.getQuantita() <= 0) continue;

            Settore settore = settoreRepository.findById(articolo.getSettoreId())
                    .orElseThrow(() -> new RuntimeException("Settore non trovato!"));

            // In questa fase, calcoliamo sempre il prezzo pieno. Lo sconto si sceglie nella vista.
            BigDecimal prezzoArticolo = settore.getPrezzoBase().multiply(new BigDecimal(articolo.getQuantita()));
            articoliRiepilogo.add(new RiepilogoArticolo(settore, articolo.getQuantita(), prezzoArticolo));
            prezzoTotale = prezzoTotale.add(prezzoArticolo);
        }

        model.addAttribute("articoliRiepilogo", articoliRiepilogo);
        model.addAttribute("prezzoTotale", prezzoTotale);
        model.addAttribute("carrelloConfermato", carrello);
        // Passiamo il ruolo per decidere se mostrare la colonna sconti
        model.addAttribute("effectiveRole", getEffectiveRole(authentication));

        return "riepilogo-ordine";
    }

    @PostMapping("/utente/conferma-ordine")
    public String confermaOrdine(
            @ModelAttribute("carrelloConfermato") CarrelloDTO carrello,
            // NUOVO PARAMETRO: l'ID del settore a cui applicare lo sconto.
            // 'required = false' per non dare errore se l'utente non è abbonato.
            @RequestParam(name = "settoreIdScontato", required = false) Long settoreIdScontato,
            Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/";
        }

        OidcUser principal = (OidcUser) authentication.getPrincipal();
        String userId = principal.getName();
        Utente utente = utenteRepository.findById(userId).orElseGet(() ->
                utenteRepository.save(new Utente(userId, principal.getPreferredUsername(), principal.getEmail()))
        );

        String effectiveRole = getEffectiveRole(authentication);
        boolean isAbbonato = effectiveRole.equals("utente_abbonato");

        for (ArticoloCarrelloDTO articolo : carrello.getArticoli()) {
            if (articolo.getQuantita() <= 0) continue;

            Settore settore = settoreRepository.findById(articolo.getSettoreId()).orElseThrow();

            for (int i = 0; i < articolo.getQuantita(); i++) {
                BigDecimal prezzoBiglietto = settore.getPrezzoBase(); // Prezzo pieno di default

                // SE l'utente è abbonato E questo è il biglietto scelto per lo sconto...
                if (isAbbonato && settore.getId().equals(settoreIdScontato)) {
                    prezzoBiglietto = settore.getPrezzoBase().multiply(new BigDecimal("0.95"));
                    // Disattiviamo la possibilità di usare di nuovo lo sconto in questo stesso ordine
                    settoreIdScontato = -1L; // Impostiamo a un valore non valido
                }

                Biglietto biglietto = new Biglietto(utente, settore, prezzoBiglietto);
                bigliettoRepository.save(biglietto);
            }
        }

        return "redirect:/spettacoli?acquisto=successo";
    }

    private String getEffectiveRole(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "none";
        }
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(auth -> auth.replace("ROLE_", ""))
                .collect(Collectors.toSet());

        if (roles.contains("admin")) return "admin";
        if (roles.contains("operatore_botteghino")) return "operatore_botteghino";
        if (roles.contains("utente_abbonato")) return "utente_abbonato";
        return "utente_base";
    }

    @Data
    public static class RiepilogoArticolo {
        private final Settore settore;
        private final int quantita;
        private final BigDecimal prezzoCalcolato;
    }

    // Altri metodi come diventaAbbonato, cancellaAbbonamento, etc.
    @PostMapping("/utente/abbonati")
    public String diventaAbbonato(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            keycloakAdminService.promoteUserToAbbonato(userId);

            List<GrantedAuthority> updatedAuthorities = new ArrayList<>(token.getAuthorities());
            updatedAuthorities.add(new SimpleGrantedAuthority("ROLE_utente_abbonato"));

            Authentication newAuth = new OAuth2AuthenticationToken(
                    token.getPrincipal(),
                    updatedAuthorities,
                    token.getAuthorizedClientRegistrationId()
            );
            SecurityContextHolder.getContext().setAuthentication(newAuth);
            return "redirect:/spettacoli?abbonamento=successo";
        }
        return "redirect:/spettacoli";
    }

    @PostMapping("/utente/cancella-abbonamento")
    public String cancellaAbbonamento(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            keycloakAdminService.demoteUserFromAbbonato(userId);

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

    @GetMapping("/botteghino")
    public String visualizzaBotteghino(
            @RequestParam(name = "query", required = false) String query,
            Model model) {

        // 1. Lista per contenere le entità recuperate dal DB
        List<Biglietto> bigliettiTrovati;

        // 2. Logica di ricerca: se l'utente ha cercato qualcosa...
        if (query != null && !query.trim().isEmpty()) {
            // ...cerca l'utente per ID, email o username
            Optional<Utente> utenteOpt = utenteRepository.findById(query)
                    .or(() -> utenteRepository.findByEmail(query))
                    .or(() -> utenteRepository.findByUsername(query));

            if (utenteOpt.isPresent()) {
                // Se l'utente è stato trovato, recupera solo i suoi biglietti
                bigliettiTrovati = bigliettoRepository.findByUtente(utenteOpt.get());
            } else {
                // Se l'utente non è stato trovato, la lista rimane vuota
                bigliettiTrovati = new ArrayList<>();
            }
            model.addAttribute("searchQuery", query);
        } else {
            // ...altrimenti, se non c'è ricerca, recupera TUTTI i biglietti
            bigliettiTrovati = bigliettoRepository.findAll();
        }

        // 3. Trasformazione in DTO (IL PASSAGGIO CHIAVE CHE RISOLVE IL PROBLEMA)
        // Prepariamo un formattatore per la data
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        // Trasformiamo la lista di entità 'Biglietto' in una lista di 'BigliettoDTO'
        List<BigliettoDTO> bigliettiDto = bigliettiTrovati.stream()
                .map(biglietto -> new BigliettoDTO(
                        biglietto.getId(),
                        // Controlli di nullità per sicurezza
                        biglietto.getUtente() != null ? biglietto.getUtente().getEmail() : "N/D",
                        biglietto.getSettore() != null && biglietto.getSettore().getSpettacolo() != null ? biglietto.getSettore().getSpettacolo().getTitolo() : "N/D",
                        biglietto.getSettore() != null ? biglietto.getSettore().getNome() : "N/D",
                        biglietto.getDataAcquisto() != null ? biglietto.getDataAcquisto().format(formatter) : "N/D",
                        biglietto.getPrezzoPagato()
                ))
                .collect(Collectors.toList());

        // 4. Passiamo alla pagina HTML la lista di DTO, che è sicura da visualizzare
        model.addAttribute("biglietti", bigliettiDto);

        return "botteghino";
    }
}