package com.teatro.sicuro.biglietteria.model;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

// Rappresenta l'intero carrello inviato dal form
@Data
public class CarrelloDTO {
    private List<ArticoloCarrelloDTO> articoli = new ArrayList<>();
}