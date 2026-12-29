package tn.tp.dev.espece.infrastructure.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tn.tp.dev.espece.application.EncaissementIntrouvableException;
import tn.tp.dev.espece.domain.DonneeInvalideException;

@RestControllerAdvice
class GestionErreurs extends ResponseEntityExceptionHandler {

    @ExceptionHandler(DonneeInvalideException.class)
    ProblemDetail donneeInvalide(DonneeInvalideException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(EncaissementIntrouvableException.class)
    ProblemDetail introuvable(EncaissementIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
