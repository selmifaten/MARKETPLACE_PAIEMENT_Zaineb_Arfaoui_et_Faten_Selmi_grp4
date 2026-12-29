package tn.tp.dev.carte.domain;

public class AutorisationCarteFactory {

    /** Crée une autorisation déjà décidée : accordée avec son numéro, ou refusée avec son motif. */
    public AutorisationCarte creer(DemandeAutorisation demande, ResultatVerification resultat) {
        return new AutorisationCarte(demande, resultat);
    }
}
