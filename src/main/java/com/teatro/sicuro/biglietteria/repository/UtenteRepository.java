package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Utente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UtenteRepository extends JpaRepository<Utente, String> {
    // Spring Data JPA creerà automaticamente i metodi CRUD (save, findById, etc.)

    Optional<Utente> findByEmail(String email);

    // Trova un utente tramite il suo username
    Optional<Utente> findByUsername(String username);
}