package tn.tp.dev.paiement.infrastructure.api;

import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.Paiement;
import tn.tp.dev.paiement.domain.StatutPaiement;
import tn.tp.dev.paiement.domain.StatutTentative;
import tn.tp.dev.paiement.domain.Tentative;
import tn.tp.dev.paiement.domain.TypePaiement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record PaiementResponse(
        UUID id,
        String commandeId,
        String clientId,
        BigDecimal montant,
        String devise,
        TypePaiement type,
        StatutPaiement statut,
        Instant dateCreation,
        Instant dateConfirmation,
        List<TentativeResponse> tentatives) {

    record TentativeResponse(
            String id,
            TypePaiement type,
            StatutTentative statut,
            String referenceExterne,
            MotifRefus motifRefus,
            Instant dateDebut,
            Instant dateFin) {

        static TentativeResponse de(Tentative t) {
            return new TentativeResponse(t.getId().valeur(), t.getType(), t.getStatut(),
                    t.getReferenceExterne(), t.getMotifRefus(), t.getDateDebut(), t.getDateFin());
        }
    }

    static PaiementResponse de(Paiement p) {
        return new PaiementResponse(p.getId(), p.getCommandeId().valeur(), p.getClientId().valeur(),
                p.getMontant().valeur(), p.getMontant().devise(), p.getType(), p.getStatut(),
                p.getDateCreation(), p.getDateConfirmation(),
                p.getTentatives().stream().map(TentativeResponse::de).toList());
    }
}
