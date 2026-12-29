package tn.tp.dev.espece.domain;

public class EncaissementFactory {

    /** Crée un encaissement déjà décidé : accepté avec son reçu, ou refusé avec son motif. */
    public EncaissementEspeces creer(DemandeEncaissement demande, ResultatVerification resultat) {
        return new EncaissementEspeces(demande, resultat);
    }
}
