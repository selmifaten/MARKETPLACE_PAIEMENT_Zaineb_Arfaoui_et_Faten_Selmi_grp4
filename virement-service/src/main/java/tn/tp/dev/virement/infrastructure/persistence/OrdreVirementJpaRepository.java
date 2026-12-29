package tn.tp.dev.virement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.virement.domain.OrdreVirement;

import java.util.Optional;
import java.util.UUID;

interface OrdreVirementJpaRepository extends JpaRepository<OrdreVirement, UUID> {

    Optional<OrdreVirement> findByTentativeId(String tentativeId);
}
