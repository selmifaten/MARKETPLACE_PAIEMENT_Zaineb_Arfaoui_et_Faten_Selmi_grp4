package tn.tp.dev.virement.domain;

/** Réponse du système externe. */
public sealed interface ResultatVerification {

    record Accepte() implements ResultatVerification {
    }

    record Refuse(MotifRefus motif) implements ResultatVerification {
    }
}
