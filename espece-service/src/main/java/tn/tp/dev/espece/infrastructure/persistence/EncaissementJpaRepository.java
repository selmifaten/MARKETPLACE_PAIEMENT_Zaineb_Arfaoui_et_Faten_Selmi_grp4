package tn.tp.dev.espece.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.espece.domain.EncaissementEspeces;

import java.util.Optional;
import java.util.UUID;

interface EncaissementJpaRepository extends JpaRepository<EncaissementEspeces, UUID> {

    Optional<EncaissementEspeces> findByTentativeId(String tentativeId);
}
