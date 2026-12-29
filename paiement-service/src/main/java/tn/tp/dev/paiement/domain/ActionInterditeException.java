package tn.tp.dev.paiement.domain;

/** L'action demandée est incompatible avec l'état actuel du paiement. */
public class ActionInterditeException extends RuntimeException {

    public ActionInterditeException(String message) {
        super(message);
    }
}
