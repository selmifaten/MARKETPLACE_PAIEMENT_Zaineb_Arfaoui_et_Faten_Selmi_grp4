package tn.tp.dev.carte.domain;

/** Une valeur saisie ne respecte pas le format attendu. */
public class DonneeInvalideException extends RuntimeException {

    public DonneeInvalideException(String message) {
        super(message);
    }
}
