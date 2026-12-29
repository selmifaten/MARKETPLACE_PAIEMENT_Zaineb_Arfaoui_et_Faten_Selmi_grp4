package tn.tp.dev.paiement.infrastructure.api;

import java.math.BigDecimal;

record CreerPaiementRequest(String commandeId, String clientId, BigDecimal montant, String devise) {
}
