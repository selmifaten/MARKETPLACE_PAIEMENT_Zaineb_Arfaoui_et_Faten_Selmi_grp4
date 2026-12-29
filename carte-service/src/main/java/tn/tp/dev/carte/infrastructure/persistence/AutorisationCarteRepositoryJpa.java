package tn.tp.dev.carte.infrastructure.persistence;

import org.springframework.stereotype.Repository;
import tn.tp.dev.carte.domain.AutorisationCarte;
import tn.tp.dev.carte.domain.AutorisationCarteRepository;

import java.util.Optional;

@Repository
class AutorisationCarteRepositoryJpa implements AutorisationCarteRepository {

    private final AutorisationCarteJpaRepository jpa;

    AutorisationCarteRepositoryJpa(AutorisationCarteJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public AutorisationCarte save(AutorisationCarte autorisation) {
        return jpa.save(autorisation);
    }

    @Override
    public Optional<AutorisationCarte> findByTentativeId(String tentativeId) {
        return jpa.findByTentativeId(tentativeId);
    }
}
