package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.SpettacoloFormDTO;

public interface AdminService {

    /**
     * Crea un nuovo spettacolo con le sue repliche e disponibilità,
     * eseguendo il controllo di sovrapposizione.
     * @param formDTO Il DTO con i dati provenienti dal form dell'admin.
     * @throws IllegalStateException se una replica si sovrappone con un'altra esistente.
     */
    void creaSpettacolo(SpettacoloFormDTO formDTO);
}
