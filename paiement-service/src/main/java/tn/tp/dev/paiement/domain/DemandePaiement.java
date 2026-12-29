package tn.tp.dev.paiement.domain;

import java.util.UUID;

/** Ce que l'espace commun transmet au microservice du type choisi. */
public record DemandePaiement(
        UUID paiementId,
        TentativeId tentativeId,
        Montant montant,
        InformationsPaiement informations) {
}
