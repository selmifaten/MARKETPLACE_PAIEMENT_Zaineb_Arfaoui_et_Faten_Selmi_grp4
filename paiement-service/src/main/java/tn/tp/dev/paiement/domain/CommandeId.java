package tn.tp.dev.paiement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record CommandeId(@Column(name = "commande_id") String valeur) {

    public CommandeId {
        if (valeur == null || valeur.isBlank() || valeur.length() > 255) {
            throw new DonneeInvalideException("L'identifiant de commande est obligatoire (255 caractères au plus)");
        }
    }
}
