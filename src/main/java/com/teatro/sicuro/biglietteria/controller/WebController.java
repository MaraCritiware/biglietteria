package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.*;
import com.teatro.sicuro.biglietteria.repository.*;
import com.teatro.sicuro.biglietteria.service.AcquistoService;
import com.teatro.sicuro.biglietteria.service.KeycloakAdminService;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class WebController {

    private final AcquistoService acquistoService;
    private final SpettacoloRepository spettacoloRepository;
    private final UtenteRepository utenteRepository;
    private final AcquistoRepository acquistoRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;
    private final KeycloakAdminService keycloakAdminService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public WebController(AcquistoService acquistoService, SpettacoloRepository spettacoloRepository,
                         UtenteRepository utenteRepository, AcquistoRepository acquistoRepository,
                         DisponibilitaSettoreRepository disponibilitaSettoreRepository,
                         KeycloakAdminService keycloakAdminService) {
        this.acquistoService = acquistoService;
        this.spettacoloRepository = spettacoloRepository;
        this.utenteRepository = utenteRepository;
        this.acquistoRepository = acquistoRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
        this.keycloakAdminService = keycloakAdminService;
    }

    // --- DTOs per le Viste ---
    public record DettaglioSettoreDTO(Long settoreId, String nome, int postiDisponibili, BigDecimal prezzo) {}
    public record DettaglioReplicaDTO(Long replicaId, String dataOra, List<DettaglioSettoreDTO> settori) {}
    public record BigliettoVisualizzazioneDTO(Long id, String spettacoloTitolo, String settoreNome, String dataReplica, BigDecimal prezzoPagato, String qrCode) {}
    public record AcquistoVisualizzazioneDTO(Long id, String utenteEmail, String dataAcquisto, List<BigliettoVisualizzazioneDTO> biglietti, BigDecimal totale) {}
    @Data @AllArgsConstructor
    public static class RiepilogoArticolo {
        private DisponibilitaSettore disponibilita;
        private int quantita;
        private BigDecimal prezzoCalcolato;
    }

    @GetMapping("/")
    public String home() { return "index"; }

    @GetMapping("/spettacoli")
    public String listaSpettacoli(Model model) {
        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
        return "spettacoli";
    }

    @GetMapping("/spettacolo/{spettacoloId}")
    public String dettaglioSpettacolo(@PathVariable Long spettacoloId, Model model) {
        Spettacolo spettacolo = spettacoloRepository.findById(spettacoloId).orElseThrow(() -> new RuntimeException("Spettacolo non trovato"));
        List<DettaglioReplicaDTO> replicheDTO = spettacolo.getRepliche().stream().map(replica -> {
            List<DisponibilitaSettore> disponibilita = disponibilitaSettoreRepository.findByReplicaId(replica.getId());
            List<DettaglioSettoreDTO> settoriDTO = disponibilita.stream()
                .map(d -> new DettaglioSettoreDTO(d.getId(), d.getSettore().getNome(), d.getPostiDisponibili(), d.getPrezzo()))
                .collect(Collectors.toList());
            return new DettaglioReplicaDTO(replica.getId(), replica.getDataOra().format(DATE_TIME_FORMATTER), settoriDTO);
        }).collect(Collectors.toList());

        model.addAttribute("spettacolo", spettacolo);
        model.addAttribute("repliche", replicheDTO);
        return "dettaglio-spettacolo";
    }

    @PostMapping("/utente/riepilogo-ordine")
    public String riepilogoOrdine(@ModelAttribute CarrelloDTO carrello, Model model, Authentication authentication) {
        List<RiepilogoArticolo> articoliRiepilogo = new ArrayList<>();
        BigDecimal prezzoTotale = BigDecimal.ZERO;

        for (ArticoloCarrelloDTO articolo : carrello.getArticoli()) {
            if (articolo.getQuantita() <= 0) continue;

            DisponibilitaSettore ds = disponibilitaSettoreRepository.findById(articolo.getDisponibilitaSettoreId())
                .orElseThrow(() -> new RuntimeException("Disponibilità settore non trovata!"));
            
            BigDecimal prezzoArticolo = ds.getPrezzo().multiply(new BigDecimal(articolo.getQuantita()));
            articoliRiepilogo.add(new RiepilogoArticolo(ds, articolo.getQuantita(), prezzoArticolo));
            prezzoTotale = prezzoTotale.add(prezzoArticolo);
        }

        model.addAttribute("articoliRiepilogo", articoliRiepilogo);
        model.addAttribute("prezzoTotale", prezzoTotale);
        model.addAttribute("carrelloConfermato", carrello);
        model.addAttribute("isAbbonato", getEffectiveRole(authentication).equals("utente_abbonato"));
        return "riepilogo-ordine";
    }

    @PostMapping("/utente/conferma-acquisto")
    public String confermaAcquisto(@ModelAttribute CarrelloDTO carrello,
                                   @RequestParam(name = "articoloIdScontato", required = false) Long articoloIdScontato,
                                   Authentication authentication) {
        OidcUser principal = (OidcUser) authentication.getPrincipal();
        String userId = principal.getName();
        utenteRepository.findById(userId).orElseGet(() ->
            utenteRepository.save(new Utente(userId, principal.getPreferredUsername(), principal.getEmail()))
        );

        if (carrello.getArticoli() == null || carrello.getArticoli().isEmpty()) return "redirect:/spettacoli";
        
        Long replicaId = disponibilitaSettoreRepository.findById(carrello.getArticoli().get(0).getDisponibilitaSettoreId())
            .orElseThrow().getReplica().getId();

        List<ArticoloAcquistoDTO> articoliAcquisto = carrello.getArticoli().stream()
            .map(item -> new ArticoloAcquistoDTO(item.getDisponibilitaSettoreId(), item.getQuantita()))
            .collect(Collectors.toList());

        RichiestaAcquistoDTO richiesta = new RichiestaAcquistoDTO(replicaId, articoliAcquisto);
        boolean isAbbonato = getEffectiveRole(authentication).equals("utente_abbonato");

        acquistoService.creaAcquisto(userId, richiesta, articoloIdScontato, isAbbonato);
        
        // Svuota il carrello dopo l'acquisto
        // In una implementazione reale, questo andrebbe fatto nel service o con un evento
        // Per ora, lo facciamo qui per semplicità, anche se non è perfetto.
        // La logica JavaScript che usa localStorage non verrà resettata automaticamente.
        // Aggiungeremo un parametro per dire alla vista di pulire il carrello.

        return "redirect:/utente/miei-acquisti?successo=true&clearCart=true";
    }

    @GetMapping("/utente/miei-acquisti")
    public String mieiAcquisti(Authentication authentication, Model model) {
        String userId = ((OidcUser) authentication.getPrincipal()).getName();
        List<Acquisto> acquisti = acquistoRepository.findByUtenteId(userId);
        model.addAttribute("acquisti", acquisti.stream().map(this::convertToAcquistoDTO).collect(Collectors.toList()));
        return "miei-acquisti";
    }

    @GetMapping("/botteghino")
    public String visualizzaBotteghino(@RequestParam(name = "query", required = false) String query, Model model) {
        List<Acquisto> acquistiTrovati;
        if (query != null && !query.trim().isEmpty()) {
            acquistiTrovati = utenteRepository.findByEmail(query)
                .map(utente -> acquistoRepository.findByUtenteId(utente.getId()))
                .orElse(Collections.emptyList());
        } else {
            acquistiTrovati = acquistoRepository.findAll();
        }
        model.addAttribute("acquisti", acquistiTrovati.stream().map(this::convertToAcquistoDTO).collect(Collectors.toList()));
        model.addAttribute("searchQuery", query);
        return "botteghino";
    }

    private AcquistoVisualizzazioneDTO convertToAcquistoDTO(Acquisto acquisto) {
        List<BigliettoVisualizzazioneDTO> bigliettiDto = acquisto.getBiglietti().stream()
            .map(b -> new BigliettoVisualizzazioneDTO(
                b.getId(),
                b.getDisponibilitaSettore().getReplica().getSpettacolo().getTitolo(),
                b.getDisponibilitaSettore().getSettore().getNome(),
                b.getDisponibilitaSettore().getReplica().getDataOra().format(DATE_TIME_FORMATTER),
                b.getPrezzoPagato(),
                b.getQrCode()
            )).collect(Collectors.toList());
        BigDecimal totale = bigliettiDto.stream().map(BigliettoVisualizzazioneDTO::prezzoPagato).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new AcquistoVisualizzazioneDTO(acquisto.getId(), acquisto.getUtente().getEmail(), acquisto.getDataAcquisto().format(DATE_TIME_FORMATTER), bigliettiDto, totale);
    }
    
    private String getEffectiveRole(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return "none";
        Set<String> roles = authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority).map(auth -> auth.replace("ROLE_", ""))
            .collect(Collectors.toSet());
        if (roles.contains("admin")) return "admin";
        if (roles.contains("operatore_botteghino")) return "operatore_botteghino";
        if (roles.contains("utente_abbonato")) return "utente_abbonato";
        return "utente_base";
    }

    // Metodi gestione ruoli (invariati)
    @PostMapping("/utente/abbonati")
    public String diventaAbbonato(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken token) {
            String userId = token.getPrincipal().getName();
            keycloakAdminService.promoteUserToAbbonato(userId);
            List<GrantedAuthority> updatedAuthorities = new ArrayList<>(token.getAuthorities());
            updatedAuthorities.add(new SimpleGrantedAuthority("ROLE_utente_abbonato"));
            Authentication newAuth = new OAuth2AuthenticationToken(token.getPrincipal(), updatedAuthorities, token.getAuthorizedClientRegistrationId());
            SecurityContextHolder.getContext().setAuthentication(newAuth);
            return "redirect:/spettacoli?abbonamento=successo";
        }
        return "redirect:/spettacoli";
    }
}
