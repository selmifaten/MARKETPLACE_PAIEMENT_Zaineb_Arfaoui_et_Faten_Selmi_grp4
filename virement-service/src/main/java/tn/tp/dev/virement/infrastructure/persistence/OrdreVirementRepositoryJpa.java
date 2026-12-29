package tn.tp.dev.virement.infrastructure.persistence;

import org.springframework.stereotype.Repository;
import tn.tp.dev.virement.domain.OrdreVirement;
import tn.tp.dev.virement.domain.OrdreVirementRepository;

import java.util.Optional;

@Repository
class OrdreVirementRepositoryJpa implements OrdreVirementRepository {

    private final OrdreVirementJpaRepository jpa;

    OrdreVirementRepositoryJpa(OrdreVirementJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public OrdreVirement save(OrdreVirement ordre) {
        return jpa.save(ordre);
    }

    @Override
    public Optional<OrdreVirement> findByTentativeId(String tentativeId) {
        return jpa.findByTentativeId(tentativeId);
    }
}
