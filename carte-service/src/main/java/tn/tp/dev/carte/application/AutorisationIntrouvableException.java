package tn.tp.dev.carte.application;

public class AutorisationIntrouvableException extends RuntimeException {

    public AutorisationIntrouvableException(String tentativeId) {
        super("Aucune autorisation pour la tentative " + tentativeId);
    }
}
