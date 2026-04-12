package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.*;
import com.teatro.sicuro.biglietteria.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class AcquistoServiceImpl implements AcquistoService {

    private final AcquistoRepository acquistoRepository;
    private final UtenteRepository utenteRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;

    public AcquistoServiceImpl(AcquistoRepository acquistoRepository, UtenteRepository utenteRepository,
                               DisponibilitaSettoreRepository disponibilitaSettoreRepository) {
        this.acquistoRepository = acquistoRepository;
        this.utenteRepository = utenteRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
    }

    @Override
    @Transactional
    public Acquisto creaAcquisto(String utenteId, RichiestaAcquistoDTO richiesta) {
        Utente utente = utenteRepository.findById(utenteId)
                .orElseThrow(() -> new RuntimeException("Utente non trovato con ID: " + utenteId));

        // Non abbiamo più bisogno di caricare la replica qui, la troviamo tramite la disponibilità

        // 1. Controlla la disponibilità PRIMA di modificare qualsiasi dato
        Map<Long, DisponibilitaSettore> disponibilitaMap = new HashMap<>();
        for (ArticoloAcquistoDTO articolo : richiesta.articoli()) {
            DisponibilitaSettore ds = disponibilitaSettoreRepository
                    // --- CORREZIONE QUI ---
                    .findById(articolo.disponibilitaSettoreId())
                    .orElseThrow(() -> new RuntimeException("Disponibilità non trovata per ID: " + articolo.disponibilitaSettoreId()));

            if (ds.getPostiDisponibili() < articolo.quantita()) {
                throw new RuntimeException("Posti non sufficienti per il settore " + ds.getSettore().getNome());
            }
            disponibilitaMap.put(articolo.disponibilitaSettoreId(), ds);
        }

        // 2. Se tutti i controlli sono passati, procedi con la creazione
        Acquisto nuovoAcquisto = new Acquisto(utente);

        for (ArticoloAcquistoDTO articolo : richiesta.articoli()) {
            DisponibilitaSettore ds = disponibilitaMap.get(articolo.disponibilitaSettoreId());

            for (int i = 0; i < articolo.quantita(); i++) {
                Biglietto nuovoBiglietto = new Biglietto(ds);
                nuovoAcquisto.addBiglietto(nuovoBiglietto);
            }

            // 3. Decrementa i posti disponibili
            ds.setPostiDisponibili(ds.getPostiDisponibili() - articolo.quantita());
            disponibilitaSettoreRepository.save(ds);
        }

        return acquistoRepository.save(nuovoAcquisto);
    }
}
