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
        // Validazione delle sovrapposizioni
        validaSovrapposizioni(formDTO.getRepliche());

        // Creazione
        Spettacolo nuovoSpettacolo = new Spettacolo();
        nuovoSpettacolo.setTitolo(formDTO.getTitolo());
        nuovoSpettacolo.setDescrizione(formDTO.getDescrizione());
        spettacoloRepository.save(nuovoSpettacolo);

        for (ReplicaFormDTO replicaForm : formDTO.getRepliche()) {
            salvaReplicaConDisponibilita(nuovoSpettacolo, replicaForm);
        }
    }

    @Override
    @Transactional
    public void aggiungiReplica(Long spettacoloId, ReplicaFormDTO replicaForm) {
        Spettacolo spettacolo = spettacoloRepository.findById(spettacoloId)
            .orElseThrow(() -> new RuntimeException("Spettacolo non trovato con ID: " + spettacoloId));

        // Validazione della nuova replica
        validaSovrapposizioneSingola(replicaForm);

        // Salvataggio della nuova replica e delle sue disponibilità
        salvaReplicaConDisponibilita(spettacolo, replicaForm);
    }

    private void validaSovrapposizioni(List<ReplicaFormDTO> nuoveRepliche) {
        List<Replica> tutteLeReplicheEsistenti = replicaRepository.findAll();
        for (ReplicaFormDTO nuovaReplicaForm : nuoveRepliche) {
            checkConflitto(nuovaReplicaForm, tutteLeReplicheEsistenti);
        }
    }

    private void validaSovrapposizioneSingola(ReplicaFormDTO nuovaReplicaForm) {
        List<Replica> tutteLeReplicheEsistenti = replicaRepository.findAll();
        checkConflitto(nuovaReplicaForm, tutteLeReplicheEsistenti);
    }

    private void checkConflitto(ReplicaFormDTO nuovaReplicaForm, List<Replica> esistenti) {
        LocalDateTime nuovoInizio = nuovaReplicaForm.getDataOra();
        LocalDateTime nuovoFine = nuovoInizio.plusMinutes(nuovaReplicaForm.getDurataInMinuti());

        LocalDateTime nuovoInizioConBuffer = nuovoInizio.minusMinutes(BUFFER_MINUTES);
        LocalDateTime nuovoFineConBuffer = nuovoFine.plusMinutes(BUFFER_MINUTES);

        for (Replica replicaEsistente : esistenti) {
            LocalDateTime inizioEsistente = replicaEsistente.getDataOra();
            LocalDateTime fineEsistente = inizioEsistente.plusMinutes(replicaEsistente.getDurataInMinuti());

            if (nuovoInizioConBuffer.isBefore(fineEsistente) && inizioEsistente.isBefore(nuovoFineConBuffer)) {
                throw new IllegalStateException(
                    "La replica del " + nuovoInizio.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) +
                    " si sovrappone (incluso buffer) con un evento esistente."
                );
            }
        }
    }

    private void salvaReplicaConDisponibilita(Spettacolo spettacolo, ReplicaFormDTO replicaForm) {
        Replica nuovaReplica = new Replica(spettacolo, replicaForm.getDataOra(), replicaForm.getDurataInMinuti());
        replicaRepository.save(nuovaReplica);

        for (DisponibilitaFormDTO dispForm : replicaForm.getDisponibilita()) {
            Settore settore = settoreRepository.findById(dispForm.getSettoreId())
                .orElseThrow(() -> new RuntimeException("Settore non trovato con ID: " + dispForm.getSettoreId()));
            
            DisponibilitaSettore nuovaDisp = new DisponibilitaSettore(nuovaReplica, settore, dispForm.getPosti(), dispForm.getPrezzo());
            disponibilitaSettoreRepository.save(nuovaDisp);
        }
    }
}
