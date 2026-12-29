package tn.tp.dev.carte.infrastructure.externe;

import org.springframework.stereotype.Component;
import tn.tp.dev.carte.domain.DateExpiration;
import tn.tp.dev.carte.domain.DemandeAutorisation;
import tn.tp.dev.carte.domain.MotifRefus;
import tn.tp.dev.carte.domain.ResultatVerification;
import tn.tp.dev.carte.domain.SystemeVerificationCarte;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

/**
 * Système externe simulé en local, avec des cartes fictives. Pour une vraie banque, seule cette classe
 * serait remplacée. Les soldes ne baissent pas, pour que les démonstrations soient rejouables.
 */
@Component
public class BanqueCarteSimulee implements SystemeVerificationCarte {

    private record Compte(boolean bloquee, DateExpiration expiration, String cvv, BigDecimal solde) {
    }

    private static final DateExpiration EXPIRATION = new DateExpiration(YearMonth.of(2030, 12));

    private static final Map<String, Compte> COMPTES = Map.of(
            "4242424242424242", new Compte(false, EXPIRATION, "123", new BigDecimal("5000")),
            "4000000000009995", new Compte(false, EXPIRATION, "123", new BigDecimal("10")),
            "4000000000000002", new Compte(true, EXPIRATION, "123", new BigDecimal("5000")));

    @Override
    public ResultatVerification verifier(DemandeAutorisation demande) {
        Compte compte = COMPTES.get(demande.numeroCarte());
        if (compte == null) {
            return refus(MotifRefus.CARTE_INCONNUE);
        }
        if (compte.bloquee()) {
            return refus(MotifRefus.CARTE_BLOQUEE);
        }
        if (demande.expiration().estDepassee(YearMonth.now())) {
            return refus(MotifRefus.CARTE_EXPIREE);
        }
        if (!compte.expiration().equals(demande.expiration())) {
            return refus(MotifRefus.CARTE_INCONNUE); // aucune carte ne correspond à ces informations
        }
        if (!compte.cvv().equals(demande.cvv())) {
            return refus(MotifRefus.CVV_INCORRECT);
        }
        if (compte.solde().compareTo(demande.montant().valeur()) < 0) {
            return refus(MotifRefus.SOLDE_INSUFFISANT);
        }
        return new ResultatVerification.Accepte();
    }

    private static ResultatVerification refus(MotifRefus motif) {
        return new ResultatVerification.Refuse(motif);
    }
}
