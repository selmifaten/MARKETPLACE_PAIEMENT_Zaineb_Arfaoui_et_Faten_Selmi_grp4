package tn.tp.dev.paiement.domain;

import java.util.UUID;

/** Identifie une tentative dans tous les microservices et évite le double débit. */
public record TentativeId(String valeur) {

    public TentativeId {
        if (valeur == null || valeur.isBlank()) {
            throw new DonneeInvalideException("L'identifiant de tentative est obligatoire");
        }
    }

    public static TentativeId nouveau() {
        return new TentativeId(UUID.randomUUID().toString());
    }
}
