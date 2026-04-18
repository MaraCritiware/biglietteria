package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.Acquisto;
import com.teatro.sicuro.biglietteria.model.Biglietto;
import com.teatro.sicuro.biglietteria.repository.AcquistoRepository;
import com.teatro.sicuro.biglietteria.repository.UtenteRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/botteghino")
@PreAuthorize("hasAnyRole('admin', 'operatore_botteghino')")
public class BotteghinoController {

    private final AcquistoRepository acquistoRepository;
    private final UtenteRepository utenteRepository;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // DTO interno per la vista
    public record BigliettoVisualizzazioneDTO(Long id, String spettacoloTitolo, String settoreNome, String dataReplica, BigDecimal prezzoPagato, String qrCode) {}
    public record AcquistoVisualizzazioneDTO(Long id, String utenteEmail, String dataAcquisto, List<BigliettoVisualizzazioneDTO> biglietti, BigDecimal totale) {}

    public BotteghinoController(AcquistoRepository acquistoRepository, UtenteRepository utenteRepository) {
        this.acquistoRepository = acquistoRepository;
        this.utenteRepository = utenteRepository;
    }

    @GetMapping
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
}
