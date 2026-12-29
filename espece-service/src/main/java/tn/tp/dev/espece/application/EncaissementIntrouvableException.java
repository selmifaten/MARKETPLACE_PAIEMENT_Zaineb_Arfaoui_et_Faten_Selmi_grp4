package tn.tp.dev.espece.application;

import java.util.UUID;

public class EncaissementIntrouvableException extends RuntimeException {

    public EncaissementIntrouvableException(UUID id) {
        super("Aucun encaissement avec l'identifiant " + id);
    }
}
