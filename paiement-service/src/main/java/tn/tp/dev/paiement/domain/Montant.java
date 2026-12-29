package tn.tp.dev.paiement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.Currency;

/** Somme strictement positive, avec le nombre de décimales de sa devise (3 pour le TND). */
@Embeddable
public record Montant(
        @Column(name = "montant", precision = 19, scale = 3) BigDecimal valeur,
        @Column(name = "devise", length = 3) String devise) {

    public Montant {
        if (valeur == null || valeur.signum() <= 0) {
            throw new DonneeInvalideException("Le montant doit être strictement positif");
        }
        if (valeur.precision() - valeur.scale() > 12) {
            throw new DonneeInvalideException("Le montant est trop grand");
        }
        int decimales = decimalesDe(devise);
        if (valeur.stripTrailingZeros().scale() > decimales) {
            throw new DonneeInvalideException("Le montant a trop de décimales pour la devise " + devise);
        }
        valeur = valeur.setScale(decimales);
    }

    private static int decimalesDe(String devise) {
        try {
            int decimales = Currency.getInstance(devise).getDefaultFractionDigits();
            if (decimales >= 0 && decimales <= 3) {
                return decimales;
            }
        } catch (NullPointerException | IllegalArgumentException e) {
            // traité ci-dessous
        }
        throw new DonneeInvalideException("La devise n'est pas acceptée");
    }
}
