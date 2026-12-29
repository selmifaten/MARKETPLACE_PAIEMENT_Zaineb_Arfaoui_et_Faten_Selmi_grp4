package tn.tp.dev.paiement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ClientId(@Column(name = "client_id") String valeur) {

    public ClientId {
        if (valeur == null || valeur.isBlank() || valeur.length() > 255) {
            throw new DonneeInvalideException("L'identifiant de client est obligatoire (255 caractères au plus)");
        }
    }
}
