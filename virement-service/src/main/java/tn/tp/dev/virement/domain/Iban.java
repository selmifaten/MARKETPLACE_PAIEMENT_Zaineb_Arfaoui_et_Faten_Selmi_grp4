package tn.tp.dev.virement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigInteger;
import java.util.Locale;

/** Numéro de compte international, contrôlé par le calcul modulo 97. */
@Embeddable
public record Iban(@Column(length = 34) String valeur) {

    public Iban {
        valeur = valeur == null ? "" : valeur.replace(" ", "").toUpperCase(Locale.ROOT);
        if (!valeur.matches("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}") || !respecteModulo97(valeur)) {
            throw new DonneeInvalideException("L'IBAN est invalide");
        }
    }

    /** Les 4 premiers caractères passent à la fin, puis chaque lettre devient un nombre (A=10 ... Z=35). */
    private static boolean respecteModulo97(String iban) {
        StringBuilder chiffres = new StringBuilder();
        for (char c : (iban.substring(4) + iban.substring(0, 4)).toCharArray()) {
            chiffres.append(Character.getNumericValue(c));
        }
        return new BigInteger(chiffres.toString()).mod(BigInteger.valueOf(97)).intValue() == 1;
    }

    @Override
    public String toString() {
        return "**** " + valeur.substring(valeur.length() - 4);
    }
}
