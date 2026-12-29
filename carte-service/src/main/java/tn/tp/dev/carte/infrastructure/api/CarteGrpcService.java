package tn.tp.dev.carte.infrastructure.api;

import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import tn.tp.dev.carte.application.AutorisationService;
import tn.tp.dev.carte.domain.AutorisationCarte;
import tn.tp.dev.carte.domain.DateExpiration;
import tn.tp.dev.carte.domain.DemandeAutorisation;
import tn.tp.dev.carte.domain.Montant;
import tn.tp.dev.carte.grpc.AutorisationRequest;
import tn.tp.dev.carte.grpc.AutorisationResponse;
import tn.tp.dev.carte.grpc.CarteServiceGrpc;
import tn.tp.dev.carte.grpc.ConsultationRequest;

import java.math.BigDecimal;

@GrpcService
class CarteGrpcService extends CarteServiceGrpc.CarteServiceImplBase {

    private final AutorisationService service;

    CarteGrpcService(AutorisationService service) {
        this.service = service;
    }

    /** Un refus de la banque n'est pas une erreur gRPC : la réponse contient autorisee = false et le motif. */
    @Override
    public void autoriserPaiement(AutorisationRequest requete, StreamObserver<AutorisationResponse> reponse) {
        DemandeAutorisation demande = new DemandeAutorisation(
                requete.getTentativeId(),
                new Montant(BigDecimal.valueOf(requete.getMontantMillimes(), 3), requete.getDevise()),
                requete.getNumeroCarte(),
                requete.getTitulaire(),
                DateExpiration.lire(requete.getExpiration()),
                requete.getCvv());
        repondre(service.autoriser(demande), reponse);
    }

    @Override
    public void consulterAutorisation(ConsultationRequest requete, StreamObserver<AutorisationResponse> reponse) {
        repondre(service.consulter(requete.getTentativeId()), reponse);
    }

    private static void repondre(AutorisationCarte autorisation, StreamObserver<AutorisationResponse> reponse) {
        AutorisationResponse.Builder message = AutorisationResponse.newBuilder()
                .setTentativeId(autorisation.getTentativeId())
                .setAutorisee(autorisation.estAutorisee());
        if (autorisation.estAutorisee()) {
            message.setNumeroAutorisation(autorisation.getNumeroAutorisation());
        } else {
            message.setMotifRefus(autorisation.getMotifRefus().name());
        }
        reponse.onNext(message.build());
        reponse.onCompleted();
    }
}
