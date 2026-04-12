package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Acquisto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AcquistoRepository extends JpaRepository<Acquisto, Long> {
    List<Acquisto> findByUtenteId(String utenteId);
}
