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

    public Replica(Spettacolo spettacolo, LocalDateTime dataOra) {
        this.spettacolo = spettacolo;
        this.dataOra = dataOra;
    }
}
