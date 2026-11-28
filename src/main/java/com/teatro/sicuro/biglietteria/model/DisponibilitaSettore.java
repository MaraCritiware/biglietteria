package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "disponibilita_settori", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"replica_id", "settore_id"})
})
@Data
@NoArgsConstructor
public class DisponibilitaSettore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replica_id", nullable = false)
    private Replica replica;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "settore_id", nullable = false)
    private Settore settore;

    @Column(name = "posti_disponibili", nullable = false)
    private int postiDisponibili;

    @Column(name = "prezzo", nullable = false)
    private BigDecimal prezzo;

    public DisponibilitaSettore(Replica replica, Settore settore, int postiDisponibili, BigDecimal prezzo) {
        this.replica = replica;
        this.settore = settore;
        this.postiDisponibili = postiDisponibili;
        this.prezzo = prezzo;
    }
}
