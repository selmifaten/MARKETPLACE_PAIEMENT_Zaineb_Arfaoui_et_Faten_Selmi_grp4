package tn.tp.dev.paiement.domain.evenement;

import tn.tp.dev.paiement.domain.Montant;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.time.Instant;
import java.util.UUID;

public record PaiementAccepte(
        UUID paiementId, String commandeId, Montant montant, TypePaiement type, Instant date)
        implements EvenementPaiement {
}
