package tn.tp.dev.virement.domain;

/** Demande valide reçue de l'espace commun par Kafka. */
public record DemandeVirement(
        String paiementId, String tentativeId, Montant montant, Iban ibanEmetteur, String titulaire) {

    public DemandeVirement {
        exigerTexte(paiementId, "L'identifiant de paiement");
        exigerTexte(tentativeId, "L'identifiant de tentative");
        exigerTexte(titulaire, "Le titulaire");
        if (montant == null || ibanEmetteur == null) {
            throw new DonneeInvalideException("Le montant et l'IBAN sont obligatoires");
        }
    }

    private static void exigerTexte(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank() || valeur.length() > 255) {
            throw new DonneeInvalideException(libelle + " est obligatoire (255 caractères au plus)");
        }
    }
}
