package tn.tp.dev.paiement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import tn.tp.dev.paiement.application.PaiementService;
import tn.tp.dev.paiement.application.ProcesseurPaiementFactory;
import tn.tp.dev.paiement.domain.DemandePaiement;
import tn.tp.dev.paiement.domain.Paiement;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;
import tn.tp.dev.paiement.domain.ProcesseurPaiement;
import tn.tp.dev.paiement.domain.ResultatTraitement;
import tn.tp.dev.paiement.domain.StatutPaiement;
import tn.tp.dev.paiement.domain.TentativeId;
import tn.tp.dev.paiement.domain.TypePaiement;
import tn.tp.dev.paiement.domain.evenement.PublicateurEvenements;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** Scénario 9 du plan : le microservice tombe en panne, puis le client confirme à nouveau. */
@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=false", "spring.kafka.admin.auto-create=false"})
class PanneProcesseurTest {

    @Autowired
    private PaiementService service;
    @MockBean
    private ProcesseurPaiementFactory processeurs;
    @MockBean
    private PublicateurEvenements publicateur;

    @Test
    void laMemeTentativeEstReprise() {
        List<TentativeId> recues = new ArrayList<>();
        when(processeurs.pour(TypePaiement.CARTE)).thenReturn(new ProcesseurPaiement() {
            @Override
            public TypePaiement type() {
                return TypePaiement.CARTE;
            }

            @Override
            public ResultatTraitement traiter(DemandePaiement demande) {
                recues.add(demande.tentativeId());
                if (recues.size() == 1) {
                    throw new ProcesseurIndisponibleException(type(), null);
                }
                return new ResultatTraitement.Accepte("REF-1");
            }
        });
        Paiement paiement = service.creer("CMD-PANNE", "CLI-1", new BigDecimal("120"), "TND");
        service.choisirType(paiement.getId(), TypePaiement.CARTE);
        Map<String, Object> carte = Map.of("numeroCarte", "4242424242424242", "titulaire", "Client Test",
                "expiration", "12/2030", "cvv", "123");

        assertThatThrownBy(() -> service.confirmer(paiement.getId(), carte))
                .isInstanceOf(ProcesseurIndisponibleException.class);
        assertThat(service.consulter(paiement.getId()).getStatut()).isEqualTo(StatutPaiement.EN_VERIFICATION);

        Paiement resultat = service.confirmer(paiement.getId(), carte);

        assertThat(resultat.getStatut()).isEqualTo(StatutPaiement.ACCEPTE);
        assertThat(resultat.getTentatives()).hasSize(1);
        assertThat(recues).hasSize(2);
        assertThat(recues.get(0)).isEqualTo(recues.get(1));
    }
}
