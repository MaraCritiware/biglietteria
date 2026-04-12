package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.Acquisto;
import com.teatro.sicuro.biglietteria.model.RichiestaAcquistoDTO;

public interface AcquistoService {

    /**
     * Crea un nuovo acquisto per un utente.
     *
     * @param utenteId L'ID dell'utente che effettua l'acquisto.
     * @param richiesta DTO con i dettagli della richiesta (replica e articoli).
     * @return L'acquisto creato e salvato.
     * @throws RuntimeException se la replica non esiste, se un settore non esiste,
     *                          o se i posti non sono disponibili.
     */
    Acquisto creaAcquisto(String utenteId, RichiestaAcquistoDTO richiesta);

}
