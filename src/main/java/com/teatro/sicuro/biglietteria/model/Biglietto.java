package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "biglietti")
@Data
@NoArgsConstructor
public class Biglietto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "acquisto_id", nullable = false)
    private Acquisto acquisto;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "disponibilita_settore_id", nullable = false)
    private DisponibilitaSettore disponibilitaSettore;

    @Column(name = "prezzo_pagato", nullable = false)
    private BigDecimal prezzoPagato;

    @Column(name = "qr_code", unique = true, nullable = false)
    private String qrCode;

    /**
     * Costruttore per creare un biglietto con un prezzo specifico (es. scontato).
     * @param disponibilitaSettore La disponibilità a cui questo biglietto è legato.
     * @param prezzoPagato Il prezzo effettivo pagato per questo biglietto.
     */
    public Biglietto(DisponibilitaSettore disponibilitaSettore, BigDecimal prezzoPagato) {
        this.disponibilitaSettore = disponibilitaSettore;
        this.prezzoPagato = prezzoPagato;
        this.qrCode = java.util.UUID.randomUUID().toString();
    }
}
