package tn.tp.dev.carte.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Seule forme du numéro de carte qui peut être enregistrée. */
@Embeddable
public record NumeroCarteMasque(@Column(name = "numero_masque") String valeur) {

    public static NumeroCarteMasque de(String numeroComplet) {
        return new NumeroCarteMasque("**** **** **** " + numeroComplet.substring(numeroComplet.length() - 4));
    }
}
