package tn.tp.dev.espece.infrastructure.externe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.tp.dev.espece.domain.Montant;
import tn.tp.dev.espece.domain.MotifRefus;
import tn.tp.dev.espece.domain.ResultatVerification;
import tn.tp.dev.espece.domain.SystemeVerificationCaisse;

import java.math.BigDecimal;

/** Système externe simulé en local. Pour une vraie caisse, seule cette classe serait remplacée. */
@Component
public class CaisseSimulee implements SystemeVerificationCaisse {

    private final BigDecimal plafond;

    public CaisseSimulee(@Value("${caisse.plafond}") BigDecimal plafond) {
        this.plafond = plafond;
    }

    @Override
    public ResultatVerification verifier(Montant montantDu, Montant montantRemis) {
        if (montantDu.valeur().compareTo(plafond) > 0) {
            return new ResultatVerification.Refuse(MotifRefus.PLAFOND_DEPASSE);
        }
        if (montantRemis.valeur().compareTo(montantDu.valeur()) < 0) {
            return new ResultatVerification.Refuse(MotifRefus.MONTANT_INSUFFISANT);
        }
        return new ResultatVerification.Accepte();
    }
}
