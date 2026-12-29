package tn.tp.dev.carte.infrastructure.api;

import io.grpc.Status;
import net.devh.boot.grpc.server.advice.GrpcAdvice;
import net.devh.boot.grpc.server.advice.GrpcExceptionHandler;
import tn.tp.dev.carte.application.AutorisationIntrouvableException;
import tn.tp.dev.carte.domain.DonneeInvalideException;

/** La bibliothèque gRPC exige que cette classe et ses méthodes soient publiques. */
@GrpcAdvice
public class GestionErreursGrpc {

    @GrpcExceptionHandler(DonneeInvalideException.class)
    public Status donneeInvalide(DonneeInvalideException e) {
        return Status.INVALID_ARGUMENT.withDescription(e.getMessage());
    }

    @GrpcExceptionHandler(AutorisationIntrouvableException.class)
    public Status introuvable(AutorisationIntrouvableException e) {
        return Status.NOT_FOUND.withDescription(e.getMessage());
    }
}
