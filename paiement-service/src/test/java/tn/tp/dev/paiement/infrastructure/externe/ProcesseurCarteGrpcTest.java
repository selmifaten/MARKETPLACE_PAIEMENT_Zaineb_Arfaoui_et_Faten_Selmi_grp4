package tn.tp.dev.paiement.infrastructure.externe;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tn.tp.dev.paiement.CarteServiceSimule;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.InformationsCarte;
import tn.tp.dev.paiement.domain.Montant;
import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.TentativeId;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcesseurCarteGrpcTest {

    private final CarteServiceSimule service = new CarteServiceSimule();
    private final ManagedChannel canal = ManagedChannelBuilder.forTarget(service.adresse()).usePlaintext().build();
    private final ProcesseurCarteGrpc processeur = new ProcesseurCarteGrpc(canal, Duration.ofSeconds(1));

    @AfterEach
    void arreter() {
        canal.shutdownNow();
        service.close();
    }

    @Test
    void transmetLaDemandeEtTraduitLAcceptation() {
        DemandePaiement demande = demande("4242424242424242", "Client Test", "120.5");
        assertThat(processeur.traiter(demande))
                .isEqualTo(new ResultatTraitement.Accepte("AUT-" + demande.tentativeId().valeur()));

        assertThat(service.derniereRequete().getMontantMillimes()).isEqualTo(120_500);
        assertThat(service.derniereRequete().getDevise()).isEqualTo("TND");
        assertThat(service.derniereRequete().getExpiration()).isEqualTo("12/2030");
        assertThat(service.derniereRequete().getCvv()).isEqualTo("123");
    }

    @Test
    void traduitLeRefus() {
        assertThat(processeur.traiter(demande("4000000000009995", "Client Test", "120")))
                .isEqualTo(new ResultatTraitement.Refuse(MotifRefus.SOLDE_INSUFFISANT));
    }

    @Test
    void lePlusGrandMontantAcceptePasseEnMillimes() {
        assertThat(processeur.traiter(demande("4242424242424242", "Client Test", "999999999999.999")))
                .isInstanceOf(ResultatTraitement.Accepte.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ERREUR", "SILENCE", "MOTIF INCONNU"})
    void toutProblemeRendLeServiceIndisponible(String titulaire) {
        assertThatThrownBy(() -> processeur.traiter(demande("4242424242424242", titulaire, "120")))
                .isInstanceOf(ProcesseurIndisponibleException.class);
    }

    private static DemandePaiement demande(String numero, String titulaire, String montant) {
        return new DemandePaiement(UUID.randomUUID(), TentativeId.nouveau(), new Montant(new BigDecimal(montant), "TND"),
                new InformationsCarte(numero, titulaire, YearMonth.of(2030, 12), "123"));
    }
}
