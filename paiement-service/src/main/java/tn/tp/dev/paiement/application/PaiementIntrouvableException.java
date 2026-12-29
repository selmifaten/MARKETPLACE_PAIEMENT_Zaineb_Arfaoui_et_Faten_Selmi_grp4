package tn.tp.dev.paiement.application;

import java.util.UUID;

public class PaiementIntrouvableException extends RuntimeException {

    public PaiementIntrouvableException(UUID id) {
        super("Aucun paiement avec l'identifiant " + id);
    }
}
