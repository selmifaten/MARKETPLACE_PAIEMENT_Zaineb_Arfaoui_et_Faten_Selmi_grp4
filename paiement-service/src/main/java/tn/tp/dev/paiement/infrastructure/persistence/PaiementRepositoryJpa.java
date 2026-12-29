package tn.tp.dev.paiement.infrastructure.persistence;

import org.springframework.stereotype.Repository;
import tn.tp.dev.paiement.domain.CommandeId;
import tn.tp.dev.paiement.domain.Paiement;
import tn.tp.dev.paiement.domain.PaiementRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class PaiementRepositoryJpa implements PaiementRepository {

    private final PaiementJpaRepository jpa;

    PaiementRepositoryJpa(PaiementJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Paiement save(Paiement paiement) {
        return jpa.save(paiement);
    }

    @Override
    public Optional<Paiement> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Paiement> findByIdPourModification(UUID id) {
        return jpa.verrouiller(id);
    }

    @Override
    public List<Paiement> findByCommandeId(CommandeId commandeId) {
        return jpa.findByCommandeIdValeurOrderByDateCreation(commandeId.valeur());
    }
}
