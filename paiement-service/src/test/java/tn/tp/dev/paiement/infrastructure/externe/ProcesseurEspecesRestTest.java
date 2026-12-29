package tn.tp.dev.paiement.infrastructure.externe;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.web.client.RestClient;
import tn.tp.dev.paiement.EspeceServiceSimule;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.InformationsEspeces;
import tn.tp.dev.paiement.domain.Montant;
import tn.tp.dev.paiement.domain.MotifRefus;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.TentativeId;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcesseurEspecesRestTest {

    private final EspeceServiceSimule service = new EspeceServiceSimule();
    private final ProcesseurEspecesRest processeur =
            new ProcesseurEspecesRest(RestClient.builder(), service.url(), Duration.ofSeconds(1));

    @AfterEach
    void arreter() {
        service.close();
    }

    @Test
    void transmetLaDemandeEtTraduitLAcceptation() {
        DemandePaiement demande = demande("150");
        assertThat(processeur.traiter(demande)).isInstanceOf(ResultatTraitement.Accepte.class);

        assertThat(service.derniereRequete().get("tentativeId").asText()).isEqualTo(demande.tentativeId().valeur());
        assertThat(service.derniereRequete().get("montantDu").decimalValue()).isEqualByComparingTo("120");
        assertThat(service.derniereRequete().get("montantRemis").decimalValue()).isEqualByComparingTo("150");
        assertThat(service.derniereRequete().get("devise").asText()).isEqualTo("TND");
        assertThat(service.derniereRequete().get("nomPayeur").asText()).isEqualTo("Client Test");
    }

    @Test
    void traduitLeRefus() {
        assertThat(processeur.traiter(demande("100")))
                .isEqualTo(new ResultatTraitement.Refuse(MotifRefus.MONTANT_INSUFFISANT));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "500 | {}",
            "400 | {}",
            "200 | {}",
            "200 | pas du json",
            "200 | {\"id\":\"1\",\"statut\":\"INCONNU\"}"})
    void toutProblemeRendLeServiceIndisponible(int code, String corps) {
        service.repondre(code, corps);
        indisponible();
    }

    @Test
    void delaiDepasse() {
        service.attendre(5000);
        long debut = System.nanoTime();
        indisponible();
        assertThat(Duration.ofNanos(System.nanoTime() - debut)).isLessThan(Duration.ofSeconds(3));
    }

    @Test
    void serviceArrete() {
        service.close();
        indisponible();
    }

    private void indisponible() {
        assertThatThrownBy(() -> processeur.traiter(demande("150")))
                .isInstanceOf(ProcesseurIndisponibleException.class);
    }

    private static DemandePaiement demande(String remis) {
        return new DemandePaiement(UUID.randomUUID(), TentativeId.nouveau(), new Montant(new BigDecimal("120"), "TND"),
                new InformationsEspeces("Client Test", new Montant(new BigDecimal(remis), "TND")));
    }
}
