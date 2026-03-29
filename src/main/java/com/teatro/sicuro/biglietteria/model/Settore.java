package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

@Entity
@Table(name = "settori")
@Data
public class Settore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    @Column(name = "posti_totali")
    private int postiTotali;

    @Column(name = "prezzo_base")
    private BigDecimal prezzoBase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spettacolo_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Spettacolo spettacolo;
}
