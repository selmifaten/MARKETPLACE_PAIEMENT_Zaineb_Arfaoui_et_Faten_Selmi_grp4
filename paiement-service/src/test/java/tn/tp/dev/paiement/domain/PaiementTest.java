package tn.tp.dev.paiement.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.tp.dev.paiement.domain.evenement.PaiementAccepte;
import tn.tp.dev.paiement.domain.evenement.PaiementAnnule;
import tn.tp.dev.paiement.domain.evenement.PaiementRefuse;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaiementTest {

    private static final ResultatTraitement ACCEPTE = new ResultatTraitement.Accepte("REF-1");
    private static final ResultatTraitement REFUSE = new ResultatTraitement.Refuse(MotifRefus.SOLDE_INSUFFISANT);

    private Paiement paiement;

    @BeforeEach
    void creer() {
        paiement = new PaiementFactory().depuisCommande("CMD-1", "CLI-1", new BigDecimal("120"), "TND");
    }

    @Test
    void parcoursAccepte() {
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.INITIE);
        paiement.choisirType(TypePaiement.ESPECES);
        paiement.choisirType(TypePaiement.CARTE);
        Tentative tentative = paiement.confirmer();
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.EN_VERIFICATION);

        paiement.enregistrerResultat(tentative.getId(), ACCEPTE);

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.ACCEPTE);
        assertThat(paiement.retirerEvenements()).singleElement().isInstanceOf(PaiementAccepte.class);
    }

    @Test
    void confirmerExigeUnType() {
        interdit(() -> paiement.confirmer());
    }

    @Test
    void apresUnRefusOnPeutChangerDeType() {
        paiement.choisirType(TypePaiement.CARTE);
        paiement.enregistrerResultat(paiement.confirmer().getId(), REFUSE);
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.REFUSE);
        assertThat(paiement.retirerEvenements()).singleElement().isInstanceOf(PaiementRefuse.class);

        paiement.choisirType(TypePaiement.ESPECES);
        paiement.enregistrerResultat(paiement.confirmer().getId(), ACCEPTE);

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.ACCEPTE);
        assertThat(paiement.getTentatives()).extracting(Tentative::getStatut)
                .containsExactly(StatutTentative.REFUSEE, StatutTentative.ACCEPTEE);
    }

    @Test
    void reconfirmerReprendLaMemeTentative() {
        paiement.choisirType(TypePaiement.CARTE);
        TentativeId premiere = paiement.confirmer().getId();

        assertThat(paiement.confirmer().getId()).isEqualTo(premiere);
        assertThat(paiement.getTentatives()).hasSize(1);
    }

    @Test
    void pendantLaVerificationToutEstBloque() {
        paiement.choisirType(TypePaiement.VIREMENT);
        paiement.enregistrerResultat(paiement.confirmer().getId(), new ResultatTraitement.EnAttente());

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.EN_VERIFICATION);
        interdit(() -> paiement.choisirType(TypePaiement.CARTE));
        interdit(() -> paiement.annuler());
    }

    @Test
    void unResultatRecuDeuxFoisEstIgnore() {
        paiement.choisirType(TypePaiement.VIREMENT);
        TentativeId id = paiement.confirmer().getId();
        paiement.enregistrerResultat(id, ACCEPTE);
        paiement.retirerEvenements();

        paiement.enregistrerResultat(id, REFUSE);

        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.ACCEPTE);
        assertThat(paiement.retirerEvenements()).isEmpty();
    }

    @Test
    void accepteEtAnnuleSontDefinitifs() {
        paiement.annuler();
        assertThat(paiement.retirerEvenements()).singleElement().isInstanceOf(PaiementAnnule.class);
        interdit(() -> paiement.choisirType(TypePaiement.CARTE));

        creer();
        paiement.choisirType(TypePaiement.CARTE);
        paiement.enregistrerResultat(paiement.confirmer().getId(), ACCEPTE);
        interdit(() -> paiement.annuler());
        interdit(() -> paiement.confirmer());
        interdit(() -> paiement.choisirType(TypePaiement.CARTE));
    }

    private static void interdit(org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(ActionInterditeException.class);
    }
}
