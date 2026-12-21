package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.*;
import com.teatro.sicuro.biglietteria.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class AcquistoServiceImpl implements AcquistoService {

    private final AcquistoRepository acquistoRepository;
    private final UtenteRepository utenteRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;
    private final BigliettoRepository bigliettoRepository; // Aggiunto per salvare i biglietti

    private static final BigDecimal SCONTO_ABBONATO = new BigDecimal("0.95"); // 5% di sconto

    public AcquistoServiceImpl(AcquistoRepository acquistoRepository, UtenteRepository utenteRepository,
                               DisponibilitaSettoreRepository disponibilitaSettoreRepository,
                               BigliettoRepository bigliettoRepository) {
        this.acquistoRepository = acquistoRepository;
        this.utenteRepository = utenteRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
        this.bigliettoRepository = bigliettoRepository;
    }

    @Override
    @Transactional
    public Acquisto creaAcquisto(String utenteId, RichiestaAcquistoDTO richiesta, Long articoloIdScontato, boolean isAbbonato) {
        if (richiesta.articoli() == null || richiesta.articoli().isEmpty()
                || richiesta.articoli().stream().anyMatch(a -> a == null || a.quantita() < 1
                || a.disponibilitaSettoreId() == null)) {
            throw new IllegalArgumentException("Articoli non validi");
        }
        Utente utente = utenteRepository.findById(utenteId)
                .orElseThrow(() -> new RuntimeException("Utente non trovato con ID: " + utenteId));

        Acquisto nuovoAcquisto = new Acquisto(utente);
        acquistoRepository.save(nuovoAcquisto); // Salva l'acquisto per ottenere un ID

        for (ArticoloAcquistoDTO articolo : richiesta.articoli()) {
            DisponibilitaSettore ds = disponibilitaSettoreRepository.findById(articolo.disponibilitaSettoreId())
                    .orElseThrow(() -> new RuntimeException("Disponibilità non trovata per ID: " + articolo.disponibilitaSettoreId()));

            if (ds.getPostiDisponibili() < articolo.quantita()) {
                throw new RuntimeException("Posti non sufficienti per il settore " + ds.getSettore().getNome());
            }

            for (int i = 0; i < articolo.quantita(); i++) {
                BigDecimal prezzoFinale = ds.getPrezzo();
                // Applica lo sconto solo se l'utente è abbonato e l'ID corrisponde
                if (isAbbonato && ds.getId().equals(articoloIdScontato)) {
                    prezzoFinale = prezzoFinale.multiply(SCONTO_ABBONATO);
                    // Disattiva lo sconto per i biglietti successivi dello stesso gruppo
                    articoloIdScontato = -1L; 
                }
                
                Biglietto nuovoBiglietto = new Biglietto(ds, prezzoFinale);
                nuovoBiglietto.setAcquisto(nuovoAcquisto);
                bigliettoRepository.save(nuovoBiglietto);
            }

            ds.setPostiDisponibili(ds.getPostiDisponibili() - articolo.quantita());
            disponibilitaSettoreRepository.save(ds);
        }

        return nuovoAcquisto;
    }

    @Override
    @Transactional
    public Biglietto aggiungiBigliettoAdAcquisto(Long acquistoId, Long disponibilitaSettoreId) {
        Acquisto acquisto = acquistoRepository.findById(acquistoId)
                .orElseThrow(() -> new RuntimeException("Acquisto non trovato con ID: " + acquistoId));

        DisponibilitaSettore ds = disponibilitaSettoreRepository.findById(disponibilitaSettoreId)
                .orElseThrow(() -> new RuntimeException("Disponibilità settore non trovata per ID: " + disponibilitaSettoreId));

        if (ds.getPostiDisponibili() < 1) {
            throw new RuntimeException("Posti esauriti per il settore " + ds.getSettore().getNome());
        }

        Biglietto nuovoBiglietto = new Biglietto(ds, ds.getPrezzo());
        nuovoBiglietto.setAcquisto(acquisto);
        bigliettoRepository.save(nuovoBiglietto);

        ds.setPostiDisponibili(ds.getPostiDisponibili() - 1);
        disponibilitaSettoreRepository.save(ds);

        return nuovoBiglietto;
    }
}
