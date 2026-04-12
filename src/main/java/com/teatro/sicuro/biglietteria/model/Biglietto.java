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

    public Biglietto(DisponibilitaSettore disponibilitaSettore) {
        this.disponibilitaSettore = disponibilitaSettore;
        this.prezzoPagato = disponibilitaSettore.getPrezzo();
        this.qrCode = java.util.UUID.randomUUID().toString();
    }
}
