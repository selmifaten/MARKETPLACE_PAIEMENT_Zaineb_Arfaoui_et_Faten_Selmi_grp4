package tn.tp.dev.espece.infrastructure.persistence;

import org.springframework.stereotype.Repository;
import tn.tp.dev.espece.domain.EncaissementEspeces;
import tn.tp.dev.espece.domain.EncaissementRepository;

import java.util.Optional;
import java.util.UUID;

@Repository
class EncaissementRepositoryJpa implements EncaissementRepository {

    private final EncaissementJpaRepository jpa;

    EncaissementRepositoryJpa(EncaissementJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public EncaissementEspeces save(EncaissementEspeces encaissement) {
        return jpa.save(encaissement);
    }

    @Override
    public Optional<EncaissementEspeces> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<EncaissementEspeces> findByTentativeId(String tentativeId) {
        return jpa.findByTentativeId(tentativeId);
    }
}
