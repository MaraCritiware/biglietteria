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
}
