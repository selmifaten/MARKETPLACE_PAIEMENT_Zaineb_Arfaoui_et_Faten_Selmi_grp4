package tn.tp.dev.espece.infrastructure.api;

import tn.tp.dev.espece.domain.DemandeEncaissement;
import tn.tp.dev.espece.domain.Montant;

import java.math.BigDecimal;

record EncaisserRequest(
        String tentativeId, String nomPayeur, BigDecimal montantDu, BigDecimal montantRemis, String devise) {

    DemandeEncaissement versDemande() {
        return new DemandeEncaissement(
                tentativeId, nomPayeur, new Montant(montantDu, devise), new Montant(montantRemis, devise));
    }
}
