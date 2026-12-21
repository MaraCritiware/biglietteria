package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.*;
import com.teatro.sicuro.biglietteria.repository.AcquistoRepository;
import com.teatro.sicuro.biglietteria.repository.DisponibilitaSettoreRepository;
import com.teatro.sicuro.biglietteria.repository.UtenteRepository;
import com.teatro.sicuro.biglietteria.service.AcquistoService;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping
public class AcquistoController {

    private final AcquistoService acquistoService;
    private final UtenteRepository utenteRepository;
    private final AcquistoRepository acquistoRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // DTOs interni per la visualizzazione degli acquisti
    public record BigliettoVisualizzazioneDTO(Long id, String spettacoloTitolo, String settoreNome, String dataReplica, BigDecimal prezzoPagato, String qrCode) {}
    public record AcquistoVisualizzazioneDTO(Long id, String utenteEmail, String dataAcquisto, List<BigliettoVisualizzazioneDTO> biglietti, BigDecimal totale) {}
    
    // DTO interno per il riepilogo del carrello
    @Data @AllArgsConstructor
    public static class RiepilogoArticolo {
        private DisponibilitaSettore disponibilita;
        private int quantita;
        private BigDecimal prezzoCalcolato;
    }

    public AcquistoController(AcquistoService acquistoService, UtenteRepository utenteRepository,
                            AcquistoRepository acquistoRepository, DisponibilitaSettoreRepository disponibilitaSettoreRepository) {
        this.acquistoService = acquistoService;
        this.utenteRepository = utenteRepository;
        this.acquistoRepository = acquistoRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
    }

    private static void validaCarrello(CarrelloDTO carrello) {
        if (carrello.getArticoli() == null || carrello.getArticoli().isEmpty()
                || carrello.getArticoli().stream().anyMatch(a -> a == null
                || a.getDisponibilitaSettoreId() == null || a.getQuantita() < 1)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Carrello non valido");
        }
    }

    @PostMapping("/ordini/riepilogo") // Nuovo URL per il riepilogo del carrello
    public String riepilogoOrdine(@ModelAttribute CarrelloDTO carrello, Model model, Authentication authentication) {
        validaCarrello(carrello);
        List<RiepilogoArticolo> articoliRiepilogo = new ArrayList<>();
        BigDecimal prezzoTotale = BigDecimal.ZERO;

        for (ArticoloCarrelloDTO articolo : carrello.getArticoli()) {
            DisponibilitaSettore ds = disponibilitaSettoreRepository.findById(articolo.getDisponibilitaSettoreId())
                .orElseThrow(() -> new RuntimeException("Disponibilità settore non trovata!"));
            BigDecimal prezzoArticolo = ds.getPrezzo().multiply(new BigDecimal(articolo.getQuantita()));
            articoliRiepilogo.add(new RiepilogoArticolo(ds, articolo.getQuantita(), prezzoArticolo));
            prezzoTotale = prezzoTotale.add(prezzoArticolo);
        }

        boolean isAbbonato = authentication != null && authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_utente_abbonato"));

        model.addAttribute("articoliRiepilogo", articoliRiepilogo);
        model.addAttribute("prezzoTotale", prezzoTotale);
        model.addAttribute("carrelloConfermato", carrello);
        model.addAttribute("isAbbonato", isAbbonato);
        return "riepilogo-ordine";
    }

    @PostMapping("/acquisti") // Nuovo URL per la conferma dell'acquisto (creazione risorsa Acquisto)
    public String confermaAcquisto(@ModelAttribute CarrelloDTO carrello,
                                   @RequestParam(name = "articoloIdScontato", required = false) Long articoloIdScontato,
                                   Authentication authentication) {
        validaCarrello(carrello);
        OidcUser principal = (OidcUser) authentication.getPrincipal();
        String userId = principal.getName();
        utenteRepository.findById(userId).orElseGet(() ->
            utenteRepository.save(new Utente(userId, principal.getPreferredUsername(), principal.getEmail()))
        );

        
        Long replicaId = disponibilitaSettoreRepository.findById(carrello.getArticoli().get(0).getDisponibilitaSettoreId())
            .orElseThrow().getReplica().getId();

        List<ArticoloAcquistoDTO> articoliAcquisto = carrello.getArticoli().stream()
            .map(item -> new ArticoloAcquistoDTO(item.getDisponibilitaSettoreId(), item.getQuantita()))
            .collect(Collectors.toList());

        RichiestaAcquistoDTO richiesta = new RichiestaAcquistoDTO(replicaId, articoliAcquisto);
        boolean isAbbonato = authentication != null && authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_utente_abbonato"));

        acquistoService.creaAcquisto(userId, richiesta, articoloIdScontato, isAbbonato);
        
        return "redirect:/acquisti/miei?successo=true&clearCart=true"; // Reindirizza al nuovo URL
    }

    @GetMapping("/acquisti/miei") // Nuovo URL per visualizzare i propri acquisti
    public String mieiAcquisti(Authentication authentication, Model model) {
        String userId = ((OidcUser) authentication.getPrincipal()).getName();
        List<Acquisto> acquisti = acquistoRepository.findByUtenteId(userId);
        model.addAttribute("acquisti", acquisti.stream().map(this::convertToAcquistoDTO).collect(Collectors.toList()));
        return "miei-acquisti";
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

    @PostMapping("/acquisti/{id}/biglietti")
    public String aggiungiBiglietto(@PathVariable("id") Long id,
                                    @RequestParam("disponibilitaSettoreId") Long disponibilitaSettoreId,
                                    @RequestParam(name = "query", required = false) String query) {
        try {
            PrivilegedAudit.run(PrivilegedAudit.Action.AGGIUNGI_BIGLIETTO,
                    () -> acquistoService.aggiungiBigliettoAdAcquisto(id, disponibilitaSettoreId));
            String redirectUrl = "redirect:/operatore_botteghino_dashboard?successo=true";
            if (query != null && !query.trim().isEmpty()) {
                redirectUrl += "&query=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);
            }
            return redirectUrl;
        } catch (Exception e) {
            String redirectUrl = "redirect:/operatore_botteghino_dashboard?errore=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8);
            if (query != null && !query.trim().isEmpty()) {
                redirectUrl += "&query=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);
            }
            return redirectUrl;
        }
    }
}
