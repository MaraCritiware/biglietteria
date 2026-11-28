package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Spettacolo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Questa interfaccia è necessaria per forzare l'inizializzazione del modulo JPA
@Repository
public interface SpettacoloRepository extends JpaRepository<Spettacolo, Long> {
    // Spring crea automaticamente i metodi CRUD (save, findById, findAll, ecc.)
}