package tn.tp.dev.espece.infrastructure.api;

import tn.tp.dev.espece.domain.EncaissementEspeces;
import tn.tp.dev.espece.domain.MotifRefus;
import tn.tp.dev.espece.domain.Recu;
import tn.tp.dev.espece.domain.StatutEncaissement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

record EncaissementResponse(
        UUID id,
        String tentativeId,
        String nomPayeur,
        BigDecimal montantDu,
        BigDecimal montantRemis,
        BigDecimal monnaieRendue,
        String devise,
        StatutEncaissement statut,
        MotifRefus motifRefus,
        RecuResponse recu) {

    record RecuResponse(String numero, Instant dateEmission) {
    }

    static EncaissementResponse de(EncaissementEspeces e) {
        Recu recu = e.getRecu();
        return new EncaissementResponse(e.getId(), e.getTentativeId(), e.getNomPayeur(),
                e.getMontantDu().valeur(), e.getMontantRemis().valeur(), e.getMonnaieRendue(),
                e.getMontantDu().devise(), e.getStatut(), e.getMotifRefus(),
                recu == null ? null : new RecuResponse(recu.getNumero(), recu.getDateEmission()));
    }
}
