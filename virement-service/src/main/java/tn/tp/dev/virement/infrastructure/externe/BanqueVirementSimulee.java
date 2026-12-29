package tn.tp.dev.virement.infrastructure.externe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.tp.dev.virement.domain.MotifRefus;
import tn.tp.dev.virement.domain.OrdreVirement;
import tn.tp.dev.virement.domain.ResultatVerification;
import tn.tp.dev.virement.domain.SystemeVerificationVirement;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/**
 * Système externe simulé en local, avec des comptes fictifs. Pour une vraie banque, seule cette classe
 * serait remplacée. Les soldes ne baissent pas, pour que les démonstrations soient rejouables.
 */
@Component
public class BanqueVirementSimulee implements SystemeVerificationVirement {

    private record Compte(String titulaire, BigDecimal solde) {
    }

    private static final Map<String, Compte> COMPTES = Map.of(
            "TN5910006035183598478831", new Compte("Client Test", new BigDecimal("10000")),
            "TN1408006000671012345678", new Compte("Client Test", new BigDecimal("20")));

    private final Duration delai;

    public BanqueVirementSimulee(@Value("${banque.delai}") Duration delai) {
        this.delai = delai;
    }

    @Override
    public ResultatVerification verifier(OrdreVirement ordre) {
        attendre();
        Compte compte = COMPTES.get(ordre.getIbanEmetteur().valeur());
        if (compte == null) {
            return new ResultatVerification.Refuse(MotifRefus.COMPTE_INCONNU);
        }
        if (!compte.titulaire().equalsIgnoreCase(ordre.getTitulaire().trim())) {
            return new ResultatVerification.Refuse(MotifRefus.TITULAIRE_INCORRECT);
        }
        if (compte.solde().compareTo(ordre.getMontant().valeur()) < 0) {
            return new ResultatVerification.Refuse(MotifRefus.SOLDE_INSUFFISANT);
        }
        return new ResultatVerification.Accepte();
    }

    private void attendre() {
        try {
            Thread.sleep(delai);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Vérification interrompue", e);
        }
    }
}
