package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "acquisti")
@Data
@NoArgsConstructor
public class Acquisto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utente_id", nullable = false)
    private Utente utente;

    @Column(name = "data_acquisto", nullable = false)
    private LocalDateTime dataAcquisto;

    @OneToMany(
            mappedBy = "acquisto",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Biglietto> biglietti = new ArrayList<>();

    public Acquisto(Utente utente) {
        this.utente = utente;
        this.dataAcquisto = LocalDateTime.now();
    }

    public void addBiglietto(Biglietto biglietto) {
        biglietti.add(biglietto);
        biglietto.setAcquisto(this);
    }

    public void removeBiglietto(Biglietto biglietto) {
        biglietti.remove(biglietto);
        biglietto.setAcquisto(null);
    }
}
