package com.teatro.sicuro.biglietteria.model;

import lombok.Data;

// Rappresenta una singola riga nel carrello (es. 2 biglietti per la Platea)
@Data
public class ArticoloCarrelloDTO {
    private Long settoreId;
    private int quantita;
}