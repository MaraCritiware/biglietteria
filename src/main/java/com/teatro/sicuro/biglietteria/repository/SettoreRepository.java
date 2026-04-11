package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Settore;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SettoreRepository extends JpaRepository<Settore, Long> {
    // Metodi CRUD base pronti all'uso
}