package tn.tp.dev.virement.domain.evenement;

import tn.tp.dev.virement.domain.MotifRefus;

public record VirementRejete(String paiementId, String tentativeId, String reference, MotifRefus motifRefus)
        implements EvenementVirement {
}
