package tn.tp.dev.carte.domain;

/** Demande valide reçue de l'espace commun. Le numéro complet et le CVV ne sont jamais enregistrés. */
public record DemandeAutorisation(
        String tentativeId, Montant montant, String numeroCarte, String titulaire, DateExpiration expiration, String cvv) {

    public DemandeAutorisation {
        exigerTexte(tentativeId, "L'identifiant de tentative");
        exigerTexte(titulaire, "Le titulaire");
        if (montant == null || expiration == null) {
            throw new DonneeInvalideException("Le montant et la date d'expiration sont obligatoires");
        }
        if (numeroCarte == null || !numeroCarte.matches("[0-9]{16}")) {
            throw new DonneeInvalideException("Le numéro de carte doit contenir 16 chiffres");
        }
        if (cvv == null || !cvv.matches("[0-9]{3}")) {
            throw new DonneeInvalideException("Le CVV doit contenir 3 chiffres");
        }
    }

    private static void exigerTexte(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank() || valeur.length() > 255) {
            throw new DonneeInvalideException(libelle + " est obligatoire (255 caractères au plus)");
        }
    }

    @Override
    public String toString() {
        return "DemandeAutorisation[tentativeId=" + tentativeId + "]";
    }
}
