package tn.tp.dev.virement.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tn.tp.dev.virement.infrastructure.externe.BanqueVirementSimulee;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrdreVirementTest {

    private static final Iban CLIENT = new Iban("TN59 1000 6035 1835 9847 8831");

    private static OrdreVirement ordre(String iban, String titulaire, String montant) {
        return new OrdreVirementFactory(CLIENT).creer(new DemandeVirement(
                "P-1", "T-1", new Montant(new BigDecimal(montant), "TND"), new Iban(iban), titulaire));
    }

    @ParameterizedTest
    @CsvSource({
            "TN5910006035183598478831, Client Test, 10000, VALIDE,",
            "TN5910006035183598478831, client test, 120,   VALIDE,",
            "TN5910006035183598478831, Autre,       120,   REJETE, TITULAIRE_INCORRECT",
            "TN1408006000671012345678, Client Test, 120,   REJETE, SOLDE_INSUFFISANT",
            "TN5914207207100707129648, Client Test, 120,   REJETE, COMPTE_INCONNU"})
    void decisionDeLaBanque(String iban, String titulaire, String montant, StatutVirement statut, MotifRefus motif) {
        OrdreVirement ordre = ordre(iban, titulaire, montant);
        assertThat(ordre.getStatut()).isEqualTo(StatutVirement.EN_VERIFICATION);

        ordre.decider(new BanqueVirementSimulee(Duration.ZERO).verifier(ordre));

        assertThat(ordre.getStatut()).isEqualTo(statut);
        assertThat(ordre.getMotifRefus()).isEqualTo(motif);
        assertThat(ordre.getDateDecision()).isNotNull();
    }

    @Test
    void laDecisionEstDefinitive() {
        OrdreVirement ordre = ordre(CLIENT.valeur(), "Client Test", "120");
        ordre.decider(new ResultatVerification.Accepte());
        assertThatThrownBy(() -> ordre.decider(new ResultatVerification.Accepte()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void ibanInvalideOuMasque() {
        assertThatThrownBy(() -> new Iban("TN5810006035183598478831")).isInstanceOf(DonneeInvalideException.class);
        assertThatThrownBy(() -> new Iban(null)).isInstanceOf(DonneeInvalideException.class);
        assertThat(CLIENT.toString()).isEqualTo("**** 8831");
    }
}
