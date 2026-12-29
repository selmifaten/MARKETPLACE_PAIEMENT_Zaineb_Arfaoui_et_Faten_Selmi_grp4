package tn.tp.dev.paiement;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tn.tp.dev.paiement.application.PaiementService;
import tn.tp.dev.paiement.domain.Paiement;
import tn.tp.dev.paiement.domain.StatutPaiement;
import tn.tp.dev.paiement.domain.TypePaiement;
import tn.tp.dev.paiement.domain.evenement.PaiementAccepte;
import tn.tp.dev.paiement.domain.evenement.PublicateurEvenements;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Le client clique plusieurs fois sur « Confirmer » : un seul règlement, et son résultat n'est jamais perdu. */
@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=false", "spring.kafka.admin.auto-create=false"})
class ConfirmationsSimultaneesTest {

    private static final int REPETITIONS = Integer.getInteger("repetitions", 200);
    private static final Map<String, Object> CARTE = Map.of("numeroCarte", "4242424242424242",
            "titulaire", "Client Test", "expiration", "12/2030", "cvv", "123");

    private static final CarteServiceSimule CARTE_SERVICE = new CarteServiceSimule();

    @Autowired
    private PaiementService service;
    @MockBean
    private PublicateurEvenements publicateur;

    @DynamicPropertySource
    static void adresses(DynamicPropertyRegistry proprietes) {
        proprietes.add("services.carte.adresse", CARTE_SERVICE::adresse);
    }

    @AfterAll
    static void arreter() {
        CARTE_SERVICE.close();
    }

    @Test
    void uneSeuleTentativeEtAucunResultatPerdu() throws Exception {
        List<String> anomalies = new ArrayList<>();
        Map<String, Integer> reponses = new TreeMap<>();
        try (ExecutorService clics = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < REPETITIONS; i++) {
                UUID id = service.creer("CMD-" + UUID.randomUUID(), "CLI-1", new BigDecimal("120"), "TND").getId();
                service.choisirType(id, TypePaiement.CARTE);
                Callable<String> clic = () -> {
                    try {
                        return service.confirmer(id, CARTE).getStatut().name();
                    } catch (RuntimeException e) {
                        return e.getClass().getSimpleName();
                    }
                };
                for (Future<String> reponse : clics.invokeAll(List.of(clic, clic, clic, clic))) {
                    reponses.merge(reponse.get(), 1, Integer::sum);
                }
                Paiement relu = service.consulter(id);
                if (relu.getStatut() != StatutPaiement.ACCEPTE || relu.getTentatives().size() != 1) {
                    anomalies.add(i + ":" + relu.getStatut() + "/" + relu.getTentatives().size());
                }
            }
        }
        assertThat(anomalies).isEmpty();
        verify(publicateur, times(REPETITIONS)).publier(any(PaiementAccepte.class));
        assertThat(reponses.keySet()).as("%s", reponses).isSubsetOf("ACCEPTE", "ActionInterditeException");
    }
}
