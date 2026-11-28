package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "repliche")
@Data
@NoArgsConstructor
public class Replica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spettacolo_id", nullable = false)
    private Spettacolo spettacolo;

    @Column(name = "data_ora", nullable = false)
    private LocalDateTime dataOra;

    @Column(name = "durata_in_minuti", nullable = false)
    private int durataInMinuti;

    public Replica(Spettacolo spettacolo, LocalDateTime dataOra, int durataInMinuti) {
        this.spettacolo = spettacolo;
        this.dataOra = dataOra;
        this.durataInMinuti = durataInMinuti;
    }
}
