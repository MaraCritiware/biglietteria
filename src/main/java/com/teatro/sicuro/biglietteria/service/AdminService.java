package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.ReplicaFormDTO;
import com.teatro.sicuro.biglietteria.model.SpettacoloFormDTO;

public interface AdminService {

    /**
     * Crea un nuovo spettacolo con le sue repliche e disponibilità,
     * eseguendo il controllo di sovrapposizione.
     * @param formDTO Il DTO con i dati provenienti dal form dell'admin.
     * @throws IllegalStateException se una replica si sovrappone con un'altra esistente.
     */
    void creaSpettacolo(SpettacoloFormDTO formDTO);

    /**
     * Aggiunge una nuova replica a uno spettacolo esistente,
     * eseguendo il controllo di sovrapposizione.
     * @param spettacoloId L'ID dello spettacolo a cui aggiungere la replica.
     * @param replicaForm Il DTO con i dati della nuova replica.
     * @throws IllegalStateException se la nuova replica si sovrappone con un'altra esistente.
     */
    void aggiungiReplica(Long spettacoloId, ReplicaFormDTO replicaForm);
}
