package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.*;
import com.teatro.sicuro.biglietteria.repository.DisponibilitaSettoreRepository;
import com.teatro.sicuro.biglietteria.repository.ReplicaRepository;
import com.teatro.sicuro.biglietteria.repository.SettoreRepository;
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminServiceImpl implements AdminService {

    private final SpettacoloRepository spettacoloRepository;
    private final ReplicaRepository replicaRepository;
    private final SettoreRepository settoreRepository;
    private final DisponibilitaSettoreRepository disponibilitaSettoreRepository;
    private static final int BUFFER_MINUTES = 30;

    public AdminServiceImpl(SpettacoloRepository spettacoloRepository, ReplicaRepository replicaRepository,
                            SettoreRepository settoreRepository, DisponibilitaSettoreRepository disponibilitaSettoreRepository) {
        this.spettacoloRepository = spettacoloRepository;
        this.replicaRepository = replicaRepository;
        this.settoreRepository = settoreRepository;
        this.disponibilitaSettoreRepository = disponibilitaSettoreRepository;
    }

    @Override
    @Transactional
    public void creaSpettacolo(SpettacoloFormDTO formDTO) {
        // 1. Validazione delle sovrapposizioni in Java
        List<Replica> tutteLeRepliche = replicaRepository.findAll();

        for (ReplicaFormDTO nuovaReplicaForm : formDTO.getRepliche()) {
            LocalDateTime nuovoInizio = nuovaReplicaForm.getDataOra();
            LocalDateTime nuovoFine = nuovoInizio.plusMinutes(nuovaReplicaForm.getDurataInMinuti());

            // Applica il buffer all'intervallo della nuova replica
            LocalDateTime nuovoInizioConBuffer = nuovoInizio.minusMinutes(BUFFER_MINUTES);
            LocalDateTime nuovoFineConBuffer = nuovoFine.plusMinutes(BUFFER_MINUTES);

            for (Replica replicaEsistente : tutteLeRepliche) {
                LocalDateTime inizioEsistente = replicaEsistente.getDataOra();
                LocalDateTime fineEsistente = inizioEsistente.plusMinutes(replicaEsistente.getDurataInMinuti());

                // Controlla se (InizioA < FineB) AND (InizioB < FineA)
                if (nuovoInizioConBuffer.isBefore(fineEsistente) && inizioEsistente.isBefore(nuovoFineConBuffer)) {
                    throw new IllegalStateException(
                        "La replica del " + nuovoInizio.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) +
                        " si sovrappone (incluso buffer) con un evento esistente."
                    );
                }
            }
        }

        // 2. Se non ci sono conflitti, procedi con la creazione
        Spettacolo nuovoSpettacolo = new Spettacolo();
        nuovoSpettacolo.setTitolo(formDTO.getTitolo());
        nuovoSpettacolo.setDescrizione(formDTO.getDescrizione());
        spettacoloRepository.save(nuovoSpettacolo);

        for (ReplicaFormDTO replicaForm : formDTO.getRepliche()) {
            Replica nuovaReplica = new Replica(nuovoSpettacolo, replicaForm.getDataOra(), replicaForm.getDurataInMinuti());
            replicaRepository.save(nuovaReplica);

            for (DisponibilitaFormDTO dispForm : replicaForm.getDisponibilita()) {
                Settore settore = settoreRepository.findById(dispForm.getSettoreId())
                    .orElseThrow(() -> new RuntimeException("Settore non trovato con ID: " + dispForm.getSettoreId()));
                
                DisponibilitaSettore nuovaDisp = new DisponibilitaSettore(nuovaReplica, settore, dispForm.getPosti(), dispForm.getPrezzo());
                disponibilitaSettoreRepository.save(nuovaDisp);
            }
        }
    }
}
