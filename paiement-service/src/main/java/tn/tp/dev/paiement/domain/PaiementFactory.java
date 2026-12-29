package tn.tp.dev.paiement.domain;

import java.math.BigDecimal;

public class PaiementFactory {

    /** Crée un paiement INITIE à partir d'une commande du sous-domaine Achat. */
    public Paiement depuisCommande(String commandeId, String clientId, BigDecimal montant, String devise) {
        return new Paiement(new CommandeId(commandeId), new ClientId(clientId), new Montant(montant, devise));
    }
}
