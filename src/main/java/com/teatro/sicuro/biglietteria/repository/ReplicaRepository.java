package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Replica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReplicaRepository extends JpaRepository<Replica, Long> {
    // Lasciato intenzionalmente vuoto. La logica di controllo delle sovrapposizioni
    // viene spostata nel service per garantire il funzionamento.
}
