package tn.tp.dev.paiement.domain.evenement;

import java.util.UUID;

/** Événement destiné aux autres sous-domaines (Achat, Comptabilité, Livraison). */
public sealed interface EvenementPaiement permits PaiementAccepte, PaiementRefuse, PaiementAnnule {

    UUID paiementId();

    String commandeId();
}
