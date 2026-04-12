package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Biglietto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BigliettoRepository extends JpaRepository<Biglietto, Long> {
    
    List<Biglietto> findByAcquistoId(Long acquistoId);
}
