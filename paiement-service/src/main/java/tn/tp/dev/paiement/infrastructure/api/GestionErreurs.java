package tn.tp.dev.paiement.infrastructure.api;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tn.tp.dev.paiement.application.PaiementIntrouvableException;
import tn.tp.dev.paiement.domain.ActionInterditeException;
import tn.tp.dev.paiement.domain.DonneeInvalideException;
import tn.tp.dev.paiement.domain.ProcesseurIndisponibleException;

@RestControllerAdvice
class GestionErreurs extends ResponseEntityExceptionHandler {

    @ExceptionHandler(DonneeInvalideException.class)
    ProblemDetail donneeInvalide(DonneeInvalideException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(PaiementIntrouvableException.class)
    ProblemDetail introuvable(PaiementIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ActionInterditeException.class)
    ProblemDetail actionInterdite(ActionInterditeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /** Deux requêtes simultanées sur le même paiement ou la même commande. */
    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    ProblemDetail conflit(Exception e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Le paiement a été modifié par une autre requête, consultez son état puis réessayez");
    }

    @ExceptionHandler(ProcesseurIndisponibleException.class)
    ProblemDetail indisponible(ProcesseurIndisponibleException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }
}
