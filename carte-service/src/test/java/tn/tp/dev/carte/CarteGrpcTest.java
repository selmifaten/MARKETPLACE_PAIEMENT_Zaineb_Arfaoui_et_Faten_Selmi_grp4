package tn.tp.dev.carte;

import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import tn.tp.dev.carte.grpc.AutorisationRequest;
import tn.tp.dev.carte.grpc.AutorisationResponse;
import tn.tp.dev.carte.grpc.CarteServiceGrpc;
import tn.tp.dev.carte.grpc.ConsultationRequest;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {"grpc.server.port=-1", "grpc.server.in-process-name=carte-test"})
class CarteGrpcTest {

    private final ManagedChannel canal = InProcessChannelBuilder.forName("carte-test").build();
    private final CarteServiceGrpc.CarteServiceBlockingStub client = CarteServiceGrpc.newBlockingStub(canal);

    @AfterEach
    void fermer() {
        canal.shutdownNow();
    }

    @Test
    void autoriseEtConsulte() {
        AutorisationRequest requete = requete("4242424242424242").build();
        AutorisationResponse reponse = client.autoriserPaiement(requete);

        assertThat(reponse.getAutorisee()).isTrue();
        assertThat(reponse.getNumeroAutorisation()).isNotBlank();
        assertThat(client.consulterAutorisation(ConsultationRequest.newBuilder()
                .setTentativeId(requete.getTentativeId()).build())).isEqualTo(reponse);
    }

    @Test
    void refuse() {
        AutorisationResponse reponse = client.autoriserPaiement(requete("4000000000009995").build());
        assertThat(reponse.getAutorisee()).isFalse();
        assertThat(reponse.getMotifRefus()).isEqualTo("SOLDE_INSUFFISANT");
    }

    @Test
    void uneTentativeRepeteeRenvoieLePremierResultat() {
        AutorisationRequest premiere = requete("4242424242424242").build();
        AutorisationResponse reponse = client.autoriserPaiement(premiere);
        assertThat(client.autoriserPaiement(premiere.toBuilder().setNumeroCarte("4000000000000002").build()))
                .isEqualTo(reponse);
    }

    @Test
    void appelsSimultanesPourLaMemeTentative() throws Exception {
        try (ExecutorService executeur = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 100; i++) {
                AutorisationRequest requete = requete("4242424242424242").build();
                Callable<String> appel = () -> client.autoriserPaiement(requete).getNumeroAutorisation();
                Set<String> numeros = new HashSet<>();
                for (Future<String> f : executeur.invokeAll(Collections.nCopies(4, appel))) {
                    numeros.add(f.get());
                }
                assertThat(numeros).hasSize(1);
            }
        }
    }

    @Test
    void erreurs() {
        erreur(Status.Code.INVALID_ARGUMENT, () -> client.autoriserPaiement(requete("42").build()));
        erreur(Status.Code.INVALID_ARGUMENT,
                () -> client.autoriserPaiement(requete("4242424242424242").setMontantMillimes(0).build()));
        erreur(Status.Code.NOT_FOUND, () -> client.consulterAutorisation(
                ConsultationRequest.newBuilder().setTentativeId("inconnue").build()));
    }

    private static void erreur(Status.Code code, org.assertj.core.api.ThrowableAssert.ThrowingCallable appel) {
        assertThatThrownBy(appel).isInstanceOfSatisfying(StatusRuntimeException.class,
                e -> assertThat(e.getStatus().getCode()).isEqualTo(code));
    }

    private static AutorisationRequest.Builder requete(String numero) {
        return AutorisationRequest.newBuilder().setTentativeId(UUID.randomUUID().toString())
                .setMontantMillimes(120_000).setDevise("TND").setNumeroCarte(numero)
                .setTitulaire("Client Test").setExpiration("12/2030").setCvv("123");
    }
}
