package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.DisponibilitaSettore;
import com.teatro.sicuro.biglietteria.model.Spettacolo;
import com.teatro.sicuro.biglietteria.repository.DisponibilitaSettoreRepository;
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class WebController {

    private final SpettacoloRepository spettacoloRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // DTOs interni per le viste pubbliche
    public record DettaglioSettoreDTO(Long settoreId, String nome, int postiDisponibili, BigDecimal prezzo) {}
    public record DettaglioReplicaDTO(Long replicaId, String dataOra, List<DettaglioSettoreDTO> settori) {}

    public WebController(SpettacoloRepository spettacoloRepository, DisponibilitaSettoreRepository disponibilitaSettoreRepository) {
        this.spettacoloRepository = spettacoloRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/spettacoli")
    public String listaSpettacoli(Model model) {
        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
        return "spettacoli";
    }

    @GetMapping("/spettacolo/{spettacoloId}")
    public String dettaglioSpettacolo(@PathVariable Long spettacoloId, Model model) {
        Spettacolo spettacolo = spettacoloRepository.findById(spettacoloId)
            .orElseThrow(() -> new RuntimeException("Spettacolo non trovato"));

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

    // --- METODO PER LA PAGINA DI ACCESSO NEGATO (SUPPORTA SIA GET SIA POST) ---
    @org.springframework.web.bind.annotation.RequestMapping(value = "/access-denied", method = {org.springframework.web.bind.annotation.RequestMethod.GET, org.springframework.web.bind.annotation.RequestMethod.POST})
    public String accessDenied() {
        return "access-denied";
    }
}
