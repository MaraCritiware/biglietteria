package com.teatro.sicuro.biglietteria.model;

import lombok.Data;

@Data
public class ArticoloCarrelloDTO {
    // MODIFICA: Ora usiamo l'ID della disponibilità, che lega Replica e Settore.
    private Long disponibilitaSettoreId; 
    private int quantita;
}
