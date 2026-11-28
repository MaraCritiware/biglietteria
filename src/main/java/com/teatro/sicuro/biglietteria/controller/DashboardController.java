package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.Acquisto;
import com.teatro.sicuro.biglietteria.repository.AcquistoRepository;
import com.teatro.sicuro.biglietteria.repository.DisponibilitaSettoreRepository;
import com.teatro.sicuro.biglietteria.repository.UtenteRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    private final AcquistoRepository acquistoRepository;
    private final UtenteRepository utenteRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public record SettoreDisponibileDTO(Long id, String settoreNome, BigDecimal prezzo, int postiDisponibili) {}
    public record BigliettoVisualizzazioneDTO(Long id, String spettacoloTitolo, String settoreNome, String dataReplica, BigDecimal prezzoPagato, String qrCode) {}
    public record AcquistoVisualizzazioneDTO(Long id, String utenteEmail, String dataAcquisto, List<BigliettoVisualizzazioneDTO> biglietti, BigDecimal totale, List<SettoreDisponibileDTO> settoriDisponibili) {}

    public DashboardController(AcquistoRepository acquistoRepository,
                               UtenteRepository utenteRepository,
                               DisponibilitaSettoreRepository disponibilitaSettoreRepository) {
        this.acquistoRepository = acquistoRepository;
        this.utenteRepository = utenteRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
    }

    /**
     * Dashboard dell'operatore botteghino: carica direttamente lato server
     * gli acquisti dell'utente cercato, senza chiamate asincrone secondarie.
     */
    @GetMapping("/operatore_botteghino_dashboard")
    public String getBotteghinoDashboard(@RequestParam(name = "query", required = false) String query,
                                         Model model) {
        List<Acquisto> acquistiTrovati;
        boolean hasSearched = query != null && !query.trim().isEmpty();
        if (hasSearched) {
            acquistiTrovati = utenteRepository.findByEmail(query.trim())
                .map(utente -> acquistoRepository.findByUtenteId(utente.getId()))
                .orElse(Collections.emptyList());
        } else {
            acquistiTrovati = Collections.emptyList();
        }

        model.addAttribute("acquisti", acquistiTrovati.stream().map(this::convertToAcquistoDTO).collect(Collectors.toList()));
        model.addAttribute("searchQuery", query);
        model.addAttribute("hasSearched", hasSearched);
        return "operatore_botteghino_dashboard";
    }

    /**
     * Questo metodo mappa le altre dashboard come "/admin_dashboard" alla vista HTML
     * chiamata "admin_dashboard.html".
     */
    @GetMapping("/{roleName}_dashboard")
    public String getDashboardByRole(@PathVariable String roleName,
                                    @RequestParam(name = "query", required = false) String query,
                                    Model model) {
        model.addAttribute("searchQuery", query);
        return roleName + "_dashboard";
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

        List<SettoreDisponibileDTO> settoriDisponibili = Collections.emptyList();
        if (acquisto.getBiglietti() != null && !acquisto.getBiglietti().isEmpty()) {
            Long replicaId = acquisto.getBiglietti().get(0).getDisponibilitaSettore().getReplica().getId();
            settoriDisponibili = disponibilitaSettoreRepository.findByReplicaId(replicaId).stream()
                .map(ds -> new SettoreDisponibileDTO(ds.getId(), ds.getSettore().getNome(), ds.getPrezzo(), ds.getPostiDisponibili()))
                .collect(Collectors.toList());
        }

        return new AcquistoVisualizzazioneDTO(acquisto.getId(), acquisto.getUtente().getEmail(), acquisto.getDataAcquisto().format(DATE_TIME_FORMATTER), bigliettiDto, totale, settoriDisponibili);
    }
}
