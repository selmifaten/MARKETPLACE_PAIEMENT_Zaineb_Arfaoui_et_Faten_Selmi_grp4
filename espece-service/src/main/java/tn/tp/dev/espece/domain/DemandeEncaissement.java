package tn.tp.dev.espece.domain;

/** Demande valide reçue de l'espace commun. */
public record DemandeEncaissement(String tentativeId, String nomPayeur, Montant montantDu, Montant montantRemis) {

    public DemandeEncaissement {
        exigerTexte(tentativeId, "L'identifiant de tentative");
        exigerTexte(nomPayeur, "Le nom du payeur");
        if (montantDu == null || montantRemis == null) {
            throw new DonneeInvalideException("Le montant dû et le montant remis sont obligatoires");
        }
        if (!montantDu.devise().equals(montantRemis.devise())) {
            throw new DonneeInvalideException("Le montant dû et le montant remis doivent avoir la même devise");
        }
    }

    private static void exigerTexte(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank() || valeur.length() > 255) {
            throw new DonneeInvalideException(libelle + " est obligatoire (255 caractères au plus)");
        }
    }
}
