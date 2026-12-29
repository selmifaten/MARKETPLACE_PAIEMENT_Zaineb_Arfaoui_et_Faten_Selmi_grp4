package tn.tp.dev.paiement.domain;

import java.math.BigInteger;
import java.util.Locale;

public record InformationsVirement(String iban, String titulaire) implements InformationsPaiement {

    private static final BigInteger MODULO = BigInteger.valueOf(97);

    public InformationsVirement {
        iban = iban == null ? "" : iban.replace(" ", "").toUpperCase(Locale.ROOT);
        if (!iban.matches("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}") || !respecteModulo97(iban)) {
            throw new DonneeInvalideException("L'IBAN est invalide");
        }
        if (titulaire == null || titulaire.isBlank() || titulaire.length() > 255) {
            throw new DonneeInvalideException("Le titulaire est obligatoire (255 caractères au plus)");
        }
    }

    @Override
    public TypePaiement type() {
        return TypePaiement.VIREMENT;
    }

    @Override
    public String toString() {
        return "InformationsVirement[iban=**** " + iban.substring(iban.length() - 4) + "]";
    }

    /** Les 4 premiers caractères passent à la fin, puis chaque lettre devient un nombre (A=10 ... Z=35). */
    private static boolean respecteModulo97(String iban) {
        StringBuilder chiffres = new StringBuilder();
        for (char c : (iban.substring(4) + iban.substring(0, 4)).toCharArray()) {
            chiffres.append(Character.getNumericValue(c));
        }
        return new BigInteger(chiffres.toString()).mod(MODULO).intValue() == 1;
    }
}
