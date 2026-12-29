package tn.tp.dev.carte.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tn.tp.dev.carte.infrastructure.externe.BanqueCarteSimulee;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class AutorisationCarteTest {

    private static DemandeAutorisation demande(String montant, String numero, String expiration, String cvv) {
        return new DemandeAutorisation("T-1", new Montant(new BigDecimal(montant), "TND"), numero, "Client Test",
                DateExpiration.lire(expiration), cvv);
    }

    private static AutorisationCarte autoriser(DemandeAutorisation demande) {
        return new AutorisationCarteFactory().creer(demande, new BanqueCarteSimulee().verifier(demande));
    }

    @Test
    void autoriseeAvecNumeroMasque() {
        DemandeAutorisation demande = demande("5000", "4242424242424242", "12/2030", "123");
        AutorisationCarte a = autoriser(demande);

        assertThat(a.estAutorisee()).isTrue();
        assertThat(a.getNumeroAutorisation()).startsWith("AUT-");
        assertThat(a.getNumeroMasque().valeur()).isEqualTo("**** **** **** 4242");
        assertThat(demande.toString()).doesNotContain("4242").doesNotContain("123");
    }

    @ParameterizedTest
    @CsvSource({
            "120,      4000000000009995, 12/2030, 123, SOLDE_INSUFFISANT",
            "5000.001, 4242424242424242, 12/2030, 123, SOLDE_INSUFFISANT",
            "120,      4000000000000002, 12/2030, 123, CARTE_BLOQUEE",
            "120,      5555555555554444, 12/2030, 123, CARTE_INCONNUE",
            "120,      4242424242424242, 11/2030, 123, CARTE_INCONNUE",
            "120,      4242424242424242, 01/2020, 123, CARTE_EXPIREE",
            "120,      4242424242424242, 12/2030, 999, CVV_INCORRECT"})
    void refusee(String montant, String numero, String expiration, String cvv, MotifRefus motif) {
        AutorisationCarte a = autoriser(demande(montant, numero, expiration, cvv));
        assertThat(a.getStatut()).isEqualTo(StatutAutorisation.REFUSEE);
        assertThat(a.getMotifRefus()).isEqualTo(motif);
        assertThat(a.getNumeroAutorisation()).isNull();
    }

    @Test
    void laCarteResteValableJusquALaFinDuMois() {
        DateExpiration date = DateExpiration.lire("12/2030");
        assertThat(date.estDepassee(YearMonth.of(2030, 12))).isFalse();
        assertThat(date.estDepassee(YearMonth.of(2031, 1))).isTrue();
    }
}
