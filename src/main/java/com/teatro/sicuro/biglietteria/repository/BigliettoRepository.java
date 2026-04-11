package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Biglietto;
import com.teatro.sicuro.biglietteria.model.Utente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BigliettoRepository extends JpaRepository<Biglietto, Long> {
    // Metodi CRUD base pronti all'uso
    List<Biglietto> findByUtente(Utente utente);
}