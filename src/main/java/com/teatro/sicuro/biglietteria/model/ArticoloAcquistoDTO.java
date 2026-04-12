package com.teatro.sicuro.biglietteria.model;

// Trasformato in record per semplicità e correttezza, con il campo giusto.
public record ArticoloAcquistoDTO(
    Long disponibilitaSettoreId,
    int quantita
) {}
