package tn.tp.dev.paiement.domain;

/** Le microservice ne répond pas : on ne sait pas si la demande a été traitée. */
public class ProcesseurIndisponibleException extends RuntimeException {

    public ProcesseurIndisponibleException(TypePaiement type, Throwable cause) {
        super("Le service de paiement " + type + " est indisponible, vous pouvez confirmer à nouveau", cause);
    }
}
