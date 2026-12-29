package tn.tp.dev.virement.domain.evenement;

public record VirementValide(String paiementId, String tentativeId, String reference) implements EvenementVirement {
}
