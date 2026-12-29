package tn.tp.dev.carte.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.carte.domain.AutorisationCarte;

import java.util.Optional;
import java.util.UUID;

interface AutorisationCarteJpaRepository extends JpaRepository<AutorisationCarte, UUID> {

    Optional<AutorisationCarte> findByTentativeId(String tentativeId);
}
