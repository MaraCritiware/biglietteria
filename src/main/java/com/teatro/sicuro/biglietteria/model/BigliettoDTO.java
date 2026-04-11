package com.teatro.sicuro.biglietteria.model;

import java.math.BigDecimal;

/**
 * Data Transfer Object per rappresentare un biglietto nella vista del botteghino.
 * Contiene solo dati semplici (String, Long, BigDecimal) per evitare problemi
 * di Lazy Initialization nella vista.
 */
public record BigliettoDTO(
        Long id,
        String utenteEmail,
        String spettacoloTitolo,
        String settoreNome,
        String dataAcquisto,
        BigDecimal prezzoPagato
) {}