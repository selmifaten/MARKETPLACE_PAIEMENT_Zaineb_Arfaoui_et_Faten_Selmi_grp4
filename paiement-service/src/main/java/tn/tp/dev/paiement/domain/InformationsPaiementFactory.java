package tn.tp.dev.paiement.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Connaît les champs de chaque type et les transforme en value object valide. */
public class InformationsPaiementFactory {

    public List<ChampASaisir> champs(TypePaiement type) {
        return switch (type) {
            case CARTE -> List.of(
                    new ChampASaisir("numeroCarte", "Numéro de carte", "16 chiffres"),
                    new ChampASaisir("titulaire", "Titulaire", "texte"),
                    new ChampASaisir("expiration", "Date d'expiration", "MM/AAAA"),
                    new ChampASaisir("cvv", "CVV", "3 chiffres"));
            case VIREMENT -> List.of(
                    new ChampASaisir("iban", "IBAN", "IBAN"),
                    new ChampASaisir("titulaire", "Titulaire du compte", "texte"));
            case ESPECES -> List.of(
                    new ChampASaisir("nomPayeur", "Nom du payeur", "texte"),
                    new ChampASaisir("montantRemis", "Montant remis", "nombre"));
        };
    }

    public InformationsPaiement creer(TypePaiement type, Map<String, Object> saisie, String devise) {
        return switch (type) {
            case CARTE -> new InformationsCarte(
                    texte(saisie, "numeroCarte"),
                    texte(saisie, "titulaire"),
                    InformationsCarte.lireExpiration(texte(saisie, "expiration")),
                    texte(saisie, "cvv"));
            case VIREMENT -> new InformationsVirement(texte(saisie, "iban"), texte(saisie, "titulaire"));
            case ESPECES -> new InformationsEspeces(
                    texte(saisie, "nomPayeur"),
                    new Montant(nombre(saisie, "montantRemis"), devise));
        };
    }

    private static String texte(Map<String, Object> saisie, String champ) {
        Object valeur = saisie.get(champ);
        return valeur == null ? null : valeur.toString().trim();
    }

    private static BigDecimal nombre(Map<String, Object> saisie, String champ) {
        try {
            return new BigDecimal(texte(saisie, champ));
        } catch (NullPointerException | NumberFormatException e) {
            throw new DonneeInvalideException("Le champ " + champ + " doit être un nombre");
        }
    }
}
