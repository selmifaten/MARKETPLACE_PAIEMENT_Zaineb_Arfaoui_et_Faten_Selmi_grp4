package tn.tp.dev.paiement.domain;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/** Jamais enregistrées : elles ne font que transiter vers carte-service. */
public record InformationsCarte(String numeroCarte, String titulaire, YearMonth expiration, String cvv)
        implements InformationsPaiement {

    private static final DateTimeFormatter FORMAT_EXPIRATION = DateTimeFormatter.ofPattern("MM/yyyy");

    public InformationsCarte {
        numeroCarte = numeroCarte == null ? "" : numeroCarte.replace(" ", "");
        if (!numeroCarte.matches("[0-9]{16}") || !respecteLuhn(numeroCarte)) {
            throw new DonneeInvalideException("Le numéro de carte est invalide");
        }
        if (titulaire == null || titulaire.isBlank() || titulaire.length() > 255) {
            throw new DonneeInvalideException("Le titulaire est obligatoire (255 caractères au plus)");
        }
        if (expiration == null) {
            throw new DonneeInvalideException("La date d'expiration est obligatoire");
        }
        if (cvv == null || !cvv.matches("[0-9]{3}")) {
            throw new DonneeInvalideException("Le CVV doit contenir 3 chiffres");
        }
    }

    public static YearMonth lireExpiration(String texte) {
        try {
            return YearMonth.parse(texte, FORMAT_EXPIRATION);
        } catch (NullPointerException | DateTimeException e) {
            throw new DonneeInvalideException("La date d'expiration doit être au format MM/AAAA");
        }
    }

    @Override
    public TypePaiement type() {
        return TypePaiement.CARTE;
    }

    /** Le numéro complet et le CVV ne doivent jamais apparaître dans les logs. */
    @Override
    public String toString() {
        return "InformationsCarte[numeroCarte=**** " + numeroCarte.substring(12) + "]";
    }

    private static boolean respecteLuhn(String numero) {
        int somme = 0;
        for (int i = 0; i < numero.length(); i++) {
            int chiffre = numero.charAt(numero.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                chiffre *= 2;
                if (chiffre > 9) {
                    chiffre -= 9;
                }
            }
            somme += chiffre;
        }
        return somme % 10 == 0;
    }
}
