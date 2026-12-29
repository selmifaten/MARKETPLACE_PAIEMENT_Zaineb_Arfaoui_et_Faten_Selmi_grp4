package tn.tp.dev.paiement.infrastructure.api;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Map;

/** Champs saisis par le client, différents selon le type. */
record InformationsRequest(Map<String, Object> champs) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    InformationsRequest {
    }

    /** En mode DEBUG, Spring écrit le corps des requêtes dans les logs : la carte doit rester cachée. */
    @Override
    public String toString() {
        return "InformationsRequest[***]";
    }
}
