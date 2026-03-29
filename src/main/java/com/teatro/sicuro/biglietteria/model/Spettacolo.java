package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "spettacoli")
@Data
public class Spettacolo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titolo;

    @OneToMany(mappedBy = "spettacolo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Settore> settori = new ArrayList<>();

    /**
     * Metodo di supporto per calcolare i posti disponibili
     * sommando i posti totali di tutti i settori.
     */
    public int getPostiDisponibili() {
        return settori.stream()
                .mapToInt(Settore::getPostiTotali)
                .sum();
    }

    /**
     * Metodo di utilità per aggiungere un settore allo spettacolo.
     * Mantiene sincronizzata la relazione bidirezionale.
     */
    public void addSettore(Settore settore) {
        settori.add(settore);
        settore.setSpettacolo(this);
    }

    /**
     * Metodo di utilità per rimuovere un settore.
     * Mantiene sincronizzata la relazione bidirezionale.
     */
    public void removeSettore(Settore settore) {
        settori.remove(settore);
        settore.setSpettacolo(null);
    }
}
