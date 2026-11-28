package com.teatro.sicuro.biglietteria.service;

import com.teatro.sicuro.biglietteria.model.Acquisto;
import com.teatro.sicuro.biglietteria.model.Biglietto;
import com.teatro.sicuro.biglietteria.model.RichiestaAcquistoDTO;

public interface AcquistoService {

    /**
     * Crea un nuovo acquisto per un utente, applicando un eventuale sconto.
     *
     * @param utenteId L'ID dell'utente che effettua l'acquisto.
     * @param richiesta DTO con i dettagli della richiesta (replica e articoli).
     * @param articoloIdScontato L'ID della DisponibilitaSettore a cui applicare lo sconto (può essere null).
     * @param isAbbonato Flag che indica se l'utente ha diritto allo sconto.
     * @return L'acquisto creato e salvato.
     * @throws RuntimeException se i posti non sono disponibili.
     */
    Acquisto creaAcquisto(String utenteId, RichiestaAcquistoDTO richiesta, Long articoloIdScontato, boolean isAbbonato);

    /**
     * Aggiunge un nuovo biglietto ad un acquisto esistente (usato dall'operatore botteghino).
     *
     * @param acquistoId L'ID dell'acquisto da modificare.
     * @param disponibilitaSettoreId L'ID del settore/replica per il nuovo biglietto.
     * @return Il biglietto creato e salvato.
     * @throws RuntimeException se l'acquisto o la disponibilità non esistono o se i posti sono esauriti.
     */
    Biglietto aggiungiBigliettoAdAcquisto(Long acquistoId, Long disponibilitaSettoreId);
}
