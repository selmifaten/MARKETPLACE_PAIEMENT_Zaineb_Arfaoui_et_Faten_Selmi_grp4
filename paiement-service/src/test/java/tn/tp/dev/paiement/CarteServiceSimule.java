package tn.tp.dev.paiement;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import tn.tp.dev.carte.grpc.AutorisationRequest;
import tn.tp.dev.carte.grpc.AutorisationResponse;
import tn.tp.dev.carte.grpc.CarteServiceGrpc;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;

/** Petit serveur gRPC qui respecte le contrat de carte-service, pour tester sans le démarrer. */
public class CarteServiceSimule implements AutoCloseable {

    private Server serveur;
    private int port;
    private volatile AutorisationRequest derniereRequete;

    public CarteServiceSimule() {
        demarrer();
    }

    public final void demarrer() {
        try {
            serveur = NettyServerBuilder.forAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), port))
                    .addService(new Reponses()).build().start();
            port = serveur.getPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void arreter() {
        try {
            serveur.shutdownNow().awaitTermination();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public String adresse() {
        return "127.0.0.1:" + port;
    }

    public AutorisationRequest derniereRequete() {
        return derniereRequete;
    }

    @Override
    public void close() {
        arreter();
    }

    private class Reponses extends CarteServiceGrpc.CarteServiceImplBase {

        @Override
        public void autoriserPaiement(AutorisationRequest requete, StreamObserver<AutorisationResponse> reponse) {
            derniereRequete = requete;
            AutorisationResponse.Builder message =
                    AutorisationResponse.newBuilder().setTentativeId(requete.getTentativeId());
            switch (requete.getTitulaire()) {
                case "ERREUR" -> {
                    reponse.onError(io.grpc.Status.INTERNAL.asRuntimeException());
                    return;
                }
                case "SILENCE" -> {
                    return;
                }
                case "MOTIF INCONNU" -> message.setMotifRefus("AUTRE");
                default -> {
                    if (requete.getNumeroCarte().equals("4000000000009995")) {
                        message.setMotifRefus("SOLDE_INSUFFISANT");
                    } else {
                        message.setAutorisee(true).setNumeroAutorisation("AUT-" + requete.getTentativeId());
                    }
                }
            }
            reponse.onNext(message.build());
            reponse.onCompleted();
        }
    }
}
