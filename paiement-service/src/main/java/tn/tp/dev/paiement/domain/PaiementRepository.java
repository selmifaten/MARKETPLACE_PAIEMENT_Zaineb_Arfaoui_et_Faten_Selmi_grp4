package tn.tp.dev.paiement.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaiementRepository {

    Paiement save(Paiement paiement);

    Optional<Paiement> findById(UUID id);

    /** Réserve le paiement jusqu'à la fin de la transaction : les autres modifications attendent leur tour. */
    Optional<Paiement> findByIdPourModification(UUID id);

    List<Paiement> findByCommandeId(CommandeId commandeId);
}
