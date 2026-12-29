package tn.tp.dev.espece.domain;

import org.junit.jupiter.api.Test;
import tn.tp.dev.espece.infrastructure.externe.CaisseSimulee;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EncaissementEspecesTest {

    private final SystemeVerificationCaisse caisse = new CaisseSimulee(new BigDecimal("3000"));

    private static DemandeEncaissement demande(String du, String remis) {
        return new DemandeEncaissement("T-1", "Client Test",
                new Montant(new BigDecimal(du), "TND"), new Montant(new BigDecimal(remis), "TND"));
    }

    private EncaissementEspeces encaisser(String du, String remis) {
        DemandeEncaissement demande = demande(du, remis);
        return new EncaissementFactory().creer(demande, caisse.verifier(demande.montantDu(), demande.montantRemis()));
    }

    @Test
    void accepteAvecMonnaieEtRecu() {
        EncaissementEspeces e = encaisser("120", "150");
        assertThat(e.getStatut()).isEqualTo(StatutEncaissement.ENCAISSE);
        assertThat(e.getMonnaieRendue()).isEqualByComparingTo("30");
        assertThat(e.getRecu().getNumero()).isNotBlank();
    }

    @Test
    void montantExactEtPlafondExactSontAcceptes() {
        assertThat(encaisser("3000", "3000").getMonnaieRendue()).isEqualByComparingTo("0");
    }

    @Test
    void refuseSansMonnaieNiRecu() {
        EncaissementEspeces e = encaisser("120", "100");
        assertThat(e.getStatut()).isEqualTo(StatutEncaissement.REFUSE);
        assertThat(e.getMotifRefus()).isEqualTo(MotifRefus.MONTANT_INSUFFISANT);
        assertThat(e.getMonnaieRendue()).isNull();
        assertThat(e.getRecu()).isNull();
    }

    @Test
    void plafondDepasse() {
        assertThat(encaisser("3000.001", "4000").getMotifRefus()).isEqualTo(MotifRefus.PLAFOND_DEPASSE);
    }

    @Test
    void onNEncaisseJamaisMoinsQueLeMontantDu() {
        assertThatThrownBy(() -> new EncaissementFactory()
                .creer(demande("120", "100"), new ResultatVerification.Accepte()))
                .isInstanceOf(IllegalStateException.class);
    }
}
