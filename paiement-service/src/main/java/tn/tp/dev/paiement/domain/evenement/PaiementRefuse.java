package tn.tp.dev.paiement.domain.evenement;

import tn.tp.dev.paiement.domain.MotifRefus;

import java.time.Instant;
import java.util.UUID;

public record PaiementRefuse(UUID paiementId, String commandeId, MotifRefus motif, Instant date)
        implements EvenementPaiement {
}
