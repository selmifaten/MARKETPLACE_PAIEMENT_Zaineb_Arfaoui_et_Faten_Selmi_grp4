package tn.tp.dev.paiement.domain.evenement;

import java.time.Instant;
import java.util.UUID;

public record PaiementAnnule(UUID paiementId, String commandeId, Instant date) implements EvenementPaiement {
}
