package com.teatro.sicuro.biglietteria.repository;

import com.teatro.sicuro.biglietteria.model.DisponibilitaSettore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DisponibilitaSettoreRepository extends JpaRepository<DisponibilitaSettore, Long> {

    Optional<DisponibilitaSettore> findByReplicaIdAndSettoreId(Long replicaId, Long settoreId);

    List<DisponibilitaSettore> findByReplicaId(Long replicaId);
}
