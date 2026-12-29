package tn.tp.dev.paiement.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.tp.dev.paiement.domain.Paiement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface PaiementJpaRepository extends JpaRepository<Paiement, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paiement p where p.id = :id")
    Optional<Paiement> verrouiller(@Param("id") UUID id);

    List<Paiement> findByCommandeIdValeurOrderByDateCreation(String commandeId);
}
