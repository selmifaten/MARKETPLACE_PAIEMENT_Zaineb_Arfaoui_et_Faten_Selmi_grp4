package tn.tp.dev.paiement.domain;

public sealed interface ResultatTraitement {

    record Accepte(String reference) implements ResultatTraitement {
    }

    record Refuse(MotifRefus motif) implements ResultatTraitement {
    }

    /** Le résultat arrivera plus tard (virement). */
    record EnAttente() implements ResultatTraitement {
    }
}
