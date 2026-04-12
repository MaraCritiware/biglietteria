package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.Replica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReplicaRepository extends JpaRepository<Replica, Long> {
}
