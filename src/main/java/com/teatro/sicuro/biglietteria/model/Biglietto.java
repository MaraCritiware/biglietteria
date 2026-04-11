//package com.teatro.sicuro.biglietteria.model;
//
//import jakarta.persistence.*;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.math.BigDecimal;
//import java.time.LocalDateTime;
//
//@Entity
//@Table(name = "biglietti")
//@Data
//@NoArgsConstructor
//public class Biglietto {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @ManyToOne
//    @JoinColumn(name = "utente_id", nullable = false)
//    private Utente utente;
//
//    @ManyToOne
//    @JoinColumn(name = "settore_id", nullable = false)
//    private Settore settore;
//
//    @Column(name = "prezzo_pagato", nullable = false)
//    private BigDecimal prezzoPagato;
//
//    @Column(name = "data_acquisto", nullable = false)
//    private LocalDateTime dataAcquisto;
//
//    @Column(name = "qr_code", unique = true)
//    private String qrCode;
//
//    public Biglietto(Utente utente, Settore settore, BigDecimal prezzoPagato) {
//        this.utente = utente;
//        this.settore = settore;
//        this.prezzoPagato = prezzoPagato;
//        this.dataAcquisto = LocalDateTime.now();
//        // Genera un codice univoco per il biglietto, utile per la validazione
//        this.qrCode = java.util.UUID.randomUUID().toString();
//    }
//}
package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "biglietti")
@Data
@NoArgsConstructor
public class Biglietto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // --- MODIFICA QUI ---
    // Aggiungi (fetch = FetchType.EAGER) per caricare subito l'utente
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "utente_id", nullable = false)
    private Utente utente;

    // --- E MODIFICA QUI ---
    // Aggiungi (fetch = FetchType.EAGER) per caricare subito il settore
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "settore_id", nullable = false)
    private Settore settore;

    @Column(name = "prezzo_pagato", nullable = false)
    private BigDecimal prezzoPagato;

    @Column(name = "data_acquisto", nullable = false)
    private LocalDateTime dataAcquisto;

    @Column(name = "qr_code", unique = true)
    private String qrCode;

    public Biglietto(Utente utente, Settore settore, BigDecimal prezzoPagato) {
        this.utente = utente;
        this.settore = settore;
        this.prezzoPagato = prezzoPagato;
        this.dataAcquisto = LocalDateTime.now();
        this.qrCode = java.util.UUID.randomUUID().toString();
    }
}