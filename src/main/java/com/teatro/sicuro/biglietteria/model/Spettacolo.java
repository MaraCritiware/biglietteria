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
    
    private String descrizione;

    @OneToMany(mappedBy = "spettacolo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Replica> repliche = new ArrayList<>();

    public void addReplica(Replica replica) {
        repliche.add(replica);
        replica.setSpettacolo(this);
    }

    public void removeReplica(Replica replica) {
        repliche.remove(replica);
        replica.setSpettacolo(null);
    }
}
